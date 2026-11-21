package dev.liquidmusic.core;

import com.jcraft.jogg.Page;
import com.jcraft.jogg.Packet;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;
import com.jcraft.jorbis.VorbisFile;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Locale;

/**
 * 独立于 Minecraft 声音系统的音频解码与播放引擎。
 * 支持 OGG(Vorbis) / WAV / MP3，支持本地文件、游戏内置资源与在线链接。
 */
public final class Audio {
    public static final int MAX_BYTES = 80 * 1024 * 1024;

    private Audio() {
    }

    public interface ResourceOpener {
        InputStream open(String classpath) throws IOException;
    }

    public interface Decoder {
        AudioFormat format();

        int read(byte[] b, int off, int len) throws IOException;

        long durationMs();

        void close();
    }

    // ---------------------------------------------------------------- 加载

    public static byte[] load(Track t, Path cacheDir, ResourceOpener opener) throws IOException {
        if (t == null) throw new IOException("没有曲目");
        switch (t.type) {
            case LOCAL:
                return Files.readAllBytes(Paths.get(t.source));
            case BUILTIN: {
                InputStream in = opener == null ? null : opener.open(t.source);
                if (in == null) throw new IOException("缺少游戏内置资源: " + t.source);
                try (InputStream i = in) {
                    return readAll(i, MAX_BYTES);
                }
            }
            case URL:
            default:
                return HttpCache.fetch(t.source, cacheDir);
        }
    }

    private static byte[] readAll(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > limit) throw new IOException("音频文件超过 80MB 上限");
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    // ---------------------------------------------------------------- 解码工厂

    public static Decoder open(byte[] data, String hint) throws IOException {
        if (data == null || data.length < 4) throw new IOException("音频数据为空");
        String h = hint == null ? "" : hint.toLowerCase(Locale.ROOT);
        if (starts(data, "OggS") || h.endsWith(".ogg") || h.endsWith(".oga")) {
            return new OggDecoder(data);
        }
        if (starts(data, "RIFF") || h.endsWith(".wav")) {
            return new WavDecoder(data);
        }
        if (starts(data, "ID3") || h.endsWith(".mp3") || (data[0] == (byte) 0xFF && (data[1] & 0xE0) == 0xE0)) {
            return new Mp3Decoder(data);
        }
        // 猜测失败时依次尝试
        try {
            return new OggDecoder(data);
        } catch (Exception ignored) {
        }
        try {
            return new WavDecoder(data);
        } catch (Exception ignored) {
        }
        return new Mp3Decoder(data);
    }

    private static boolean starts(byte[] d, String s) {
        if (d.length < s.length()) return false;
        for (int i = 0; i < s.length(); i++) if ((d[i] & 0xFF) != s.charAt(i)) return false;
        return true;
    }

    // ---------------------------------------------------------------- OGG

    static final class OggDecoder implements Decoder {
        private static final int CHUNK = 8192;
        private final ByteArrayInputStream in;
        private final SyncState oy = new SyncState();
        private final StreamState os = new StreamState();
        private final Page og = new Page();
        private final Packet op = new Packet();
        private final Info vi = new Info();
        private final Comment vc = new Comment();
        private final DspState vd = new DspState();
        private final Block vb;
        private final AudioFormat format;
        private final int channels;
        private final long durationMs;
        private final float[][][] pcm = new float[1][][];
        private final int[] idx;
        private byte[] out = new byte[0];
        private int outPos;
        private byte[] bin = new byte[CHUNK];

        OggDecoder(byte[] data) throws IOException {
            in = new ByteArrayInputStream(data);
            oy.init();
            vi.init();
            vc.init();
            int pr;
            do {
                pr = oy.pageout(og);
                if (pr == 0) {
                    int index = oy.buffer(CHUNK);
                    int n = in.read(oy.data, index, CHUNK);
                    if (n <= 0) throw new IOException("OGG 数据不完整");
                    oy.wrote(n);
                }
            } while (pr <= 0);
            os.init(og.serialno());
            os.pagein(og);
            if (!nextPacket()) throw new IOException("OGG 缺少音频头");
            if (vi.synthesis_headerin(vc, op) < 0) throw new IOException("不是有效的 Vorbis 文件");
            for (int header = 1; header < 3; ) {
                if (!nextPacket()) throw new IOException("OGG 头部不完整");
                if (vi.synthesis_headerin(vc, op) < 0) throw new IOException("OGG 头部损坏");
                header++;
            }
            vd.synthesis_init(vi);
            vb = new Block(vd);
            vb.init(vd);
            channels = Math.max(1, vi.channels);
            idx = new int[channels];
            format = new AudioFormat(vi.rate > 0 ? vi.rate : 44100, 16, channels, true, false);
            durationMs = probeDuration(data, vi.rate > 0 ? vi.rate : 44100);
        }

        /** 通过扫描最后一页的 granule position 计算时长（Vorbis 的 time_total 在无缓冲时不可靠）。 */
        private static long probeDuration(byte[] data, int rate) {
            try {
                VorbisFile vf = new VorbisFile(new ByteArrayInputStream(data), null, 0);
                double t = vf.time_total(0);
                if (t > 0) return (long) (t * 1000.0);
            } catch (Throwable ignored) {
            }
            long fallback = -1;
            for (int i = data.length - 27; i >= 0; i--) {
                if (data[i] == 'O' && data[i + 1] == 'g' && data[i + 2] == 'g' && data[i + 3] == 'S'
                        && data[i + 4] == 0) {
                    long g = 0;
                    for (int b = 0; b < 8; b++) {
                        g |= ((long) (data[i + 6 + b] & 0xFF)) << (8 * b);
                    }
                    if (g > 0) {
                        if ((data[i + 5] & 0x04) != 0) return g * 1000L / rate;
                        if (fallback < 0) fallback = g;
                    }
                }
            }
            return fallback > 0 ? fallback * 1000L / rate : -1;
        }

        private boolean nextPacket() throws IOException {
            while (true) {
                int r = os.packetout(op);
                if (r > 0) return true;
                if (r == 0) {
                    int pr = oy.pageout(og);
                    if (pr == 0) {
                        int index = oy.buffer(CHUNK);
                        int n = in.read(oy.data, index, CHUNK);
                        if (n <= 0) return false;
                        oy.wrote(n);
                        continue;
                    }
                    if (pr < 0) continue;
                    os.pagein(og);
                }
            }
        }

        private boolean synthesize() throws IOException {
            while (true) {
                int r = os.packetout(op);
                if (r > 0) {
                    if (vb.synthesis(op) == 0) vd.synthesis_blockin(vb);
                    int samples = vd.synthesis_pcmout(pcm, idx);
                    if (samples > 0) {
                        out = convert(pcm[0], samples);
                        outPos = 0;
                        vd.synthesis_read(samples);
                        return true;
                    }
                    continue;
                }
                if (r == 0) {
                    int pr = oy.pageout(og);
                    if (pr == 0) {
                        int index = oy.buffer(CHUNK);
                        int n = in.read(oy.data, index, CHUNK);
                        if (n <= 0) {
                            int tail = vd.synthesis_pcmout(pcm, idx);
                            if (tail > 0) {
                                out = convert(pcm[0], tail);
                                outPos = 0;
                                vd.synthesis_read(tail);
                                return true;
                            }
                            return false;
                        }
                        oy.wrote(n);
                        continue;
                    }
                    if (pr < 0) continue;
                    os.pagein(og);
                    continue;
                }
            }
        }

        private byte[] convert(float[][] chans, int samples) {
            int ch = channels;
            if (bin.length < samples * ch * 2) bin = new byte[samples * ch * 2];
            int p = 0;
            for (int i = 0; i < samples; i++) {
                for (int c = 0; c < ch; c++) {
                    float[] arr = chans[c];
                    int at = idx[c] + i;
                    float v = at >= 0 && at < arr.length ? arr[at] : 0f;
                    int s = (int) (v * 32767f);
                    if (s > 32767) s = 32767;
                    if (s < -32768) s = -32768;
                    bin[p++] = (byte) (s & 0xFF);
                    bin[p++] = (byte) ((s >> 8) & 0xFF);
                }
            }
            byte[] res = new byte[p];
            System.arraycopy(bin, 0, res, 0, p);
            return res;
        }

        @Override
        public AudioFormat format() {
            return format;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int written = 0;
            while (written < len) {
                if (outPos >= out.length) {
                    if (!synthesize()) {
                        return written == 0 ? -1 : written;
                    }
                }
                int n = Math.min(len - written, out.length - outPos);
                System.arraycopy(out, outPos, b, off + written, n);
                outPos += n;
                written += n;
            }
            return written;
        }

        @Override
        public long durationMs() {
            return durationMs;
        }

        @Override
        public void close() {
            try {
                os.clear();
                oy.clear();
                vb.clear();
                vd.clear();
                vi.clear();
            } catch (Throwable ignored) {
            }
        }
    }

    // ---------------------------------------------------------------- WAV

    static final class WavDecoder implements Decoder {
        private final AudioInputStream stream;
        private final AudioFormat format;
        private final long durationMs;

        WavDecoder(byte[] data) throws IOException {
            AudioInputStream src;
            try {
                src = AudioSystem.getAudioInputStream(new ByteArrayInputStream(data));
            } catch (Exception e) {
                throw new IOException("WAV 解析失败", e);
            }
            AudioFormat f = src.getFormat();
            AudioFormat target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                    f.getSampleRate(), 16, f.getChannels(), f.getChannels() * 2, f.getSampleRate(), false);
            try {
                this.stream = AudioSystem.getAudioInputStream(target, src);
            } catch (Exception e) {
                throw new IOException("WAV 格式不支持: " + f, e);
            }
            this.format = target;
            long frames = src.getFrameLength();
            this.durationMs = frames > 0 ? (long) (frames * 1000.0 / f.getFrameRate()) : -1;
        }

        @Override
        public AudioFormat format() {
            return format;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            return stream.read(b, off, len);
        }

        @Override
        public long durationMs() {
            return durationMs;
        }

        @Override
        public void close() {
            try {
                stream.close();
            } catch (IOException ignored) {
            }
        }
    }

    // ---------------------------------------------------------------- MP3

    static final class Mp3Decoder implements Decoder {
        private final Bitstream bs;
        private final javazoom.jl.decoder.Decoder dec = new javazoom.jl.decoder.Decoder();
        private final AudioFormat format;
        private final long durationMs;
        private Header header;
        private byte[] out = new byte[0];
        private int outPos;

        Mp3Decoder(byte[] data) throws IOException {
            bs = new Bitstream(new ByteArrayInputStream(data));
            try {
                header = bs.readFrame();
            } catch (Exception e) {
                throw new IOException("MP3 解析失败", e);
            }
            if (header == null) throw new IOException("不是有效的 MP3 文件");
            int rate = header.frequency();
            int ch = header.mode() == Header.SINGLE_CHANNEL ? 1 : 2;
            format = new AudioFormat(rate > 0 ? rate : 44100, 16, ch, true, false);
            long dur = -1;
            try {
                int bps = header.bitrate();
                if (bps > 0) dur = (long) (data.length * 8.0 / bps * 1000.0);
            } catch (Throwable ignored) {
            }
            durationMs = dur;
        }

        private boolean decodeFrame() {
            while (true) {
                try {
                    if (header == null) header = bs.readFrame();
                    if (header == null) return false;
                    SampleBuffer sb = (SampleBuffer) dec.decodeFrame(header, bs);
                    header = null;
                    bs.closeFrame();
                    if (sb == null) continue;
                    short[] buf = sb.getBuffer();
                    int n = sb.getBufferLength();
                    if (n <= 0) continue;
                    out = new byte[n * 2];
                    for (int i = 0; i < n; i++) {
                        short s = buf[i];
                        out[i * 2] = (byte) (s & 0xFF);
                        out[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
                    }
                    outPos = 0;
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
        }

        @Override
        public AudioFormat format() {
            return format;
        }

        @Override
        public int read(byte[] b, int off, int len) {
            int written = 0;
            while (written < len) {
                if (outPos >= out.length) {
                    if (!decodeFrame()) return written == 0 ? -1 : written;
                }
                int n = Math.min(len - written, out.length - outPos);
                System.arraycopy(out, outPos, b, off + written, n);
                outPos += n;
                written += n;
            }
            return written;
        }

        @Override
        public long durationMs() {
            return durationMs;
        }

        @Override
        public void close() {
            try {
                bs.close();
            } catch (Exception ignored) {
            }
        }
    }

    // ---------------------------------------------------------------- 在线缓存

    static final class HttpCache {
        private static final HttpClient CLIENT = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        static byte[] fetch(String url, Path cacheDir) throws IOException {
            if (cacheDir != null) {
                try {
                    Files.createDirectories(cacheDir);
                    Path file = cacheDir.resolve(key(url));
                    if (Files.isRegularFile(file) && Files.size(file) > 0) {
                        return Files.readAllBytes(file);
                    }
                    byte[] data = download(url);
                    Path tmp = cacheDir.resolve(key(url) + ".part");
                    Files.write(tmp, data);
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                    return data;
                } catch (IOException e) {
                    // 缓存失败时退回直接下载
                }
            }
            return download(url);
        }

        private static byte[] download(String url) throws IOException {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .header("User-Agent", "LiquidMusic/1.0 (Minecraft mod)")
                        .GET()
                        .build();
                HttpResponse<InputStream> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() >= 400) {
                    throw new IOException("HTTP " + resp.statusCode());
                }
                try (InputStream in = resp.body()) {
                    return readAll(in, MAX_BYTES);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("下载被中断", e);
            } catch (IllegalArgumentException e) {
                throw new IOException("链接无效: " + url, e);
            }
        }

        private static String key(String url) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-1");
                byte[] d = md.digest(url.getBytes("UTF-8"));
                StringBuilder sb = new StringBuilder();
                for (byte b : d) sb.append(String.format("%02x", b));
                String ext = "";
                String clean = url;
                int q = clean.indexOf('?');
                if (q >= 0) clean = clean.substring(0, q);
                int dot = clean.lastIndexOf('.');
                if (dot >= 0 && dot > clean.lastIndexOf('/')) ext = clean.substring(dot);
                if (ext.length() > 5) ext = "";
                return sb + ext;
            } catch (Exception e) {
                return Integer.toHexString(url.hashCode());
            }
        }
    }

    // ---------------------------------------------------------------- 播放引擎

    public static final class Engine {
        public enum State {IDLE, LOADING, PLAYING, PAUSED}

        private final Path cacheDir;
        private final ResourceOpener opener;
        private volatile State state = State.IDLE;
        private volatile Track current;
        private volatile String error;
        private volatile boolean abort;
        private volatile boolean paused;
        private volatile SourceDataLine line;
        private volatile Decoder decoder;
        private volatile long frames;
        private volatile long durationMs = -1;
        private volatile int frameRate = 44100;
        private volatile int frameSize = 4;
        private volatile float volume = 0.8f;
        private volatile Runnable onEnd = () -> {
        };
        private Thread worker;

        public Engine(Path cacheDir, ResourceOpener opener) {
            this.cacheDir = cacheDir;
            this.opener = opener;
        }

        public void setOnEnd(Runnable r) {
            this.onEnd = r == null ? () -> {
            } : r;
        }

        public State state() {
            return state;
        }

        public Track current() {
            return current;
        }

        public String error() {
            return error;
        }

        public long durationMs() {
            return durationMs;
        }

        public long positionMs() {
            return frames * 1000L / Math.max(1, frameRate);
        }

        public float volume() {
            return volume;
        }

        public void setVolume(float v) {
            volume = Math.max(0f, Math.min(1f, v));
            SourceDataLine l = line;
            if (l != null) applyVolume(l);
        }

        public synchronized void play(Track t, long startMs) {
            stop();
            current = t;
            error = null;
            frames = 0;
            durationMs = -1;
            abort = false;
            paused = false;
            state = State.LOADING;
            worker = new Thread(() -> run(t, Math.max(0, startMs)), "LiquidMusic-Audio");
            worker.setDaemon(true);
            worker.start();
        }

        public synchronized void toggle() {
            if (state == State.PLAYING) pause();
            else if (state == State.PAUSED) resume();
            else if (current != null) play(current, 0);
        }

        public synchronized void pause() {
            if (state == State.PLAYING) {
                paused = true;
                SourceDataLine l = line;
                if (l != null) l.stop();
                state = State.PAUSED;
            }
        }

        public synchronized void resume() {
            if (state == State.PAUSED) {
                paused = false;
                SourceDataLine l = line;
                if (l != null) l.start();
                state = State.PLAYING;
            }
        }

        public synchronized void stop() {
            abort = true;
            paused = false;
            SourceDataLine l = line;
            line = null;
            if (l != null) {
                try {
                    l.stop();
                    l.flush();
                    l.close();
                } catch (Throwable ignored) {
                }
            }
            Decoder d = decoder;
            decoder = null;
            if (d != null) d.close();
            Thread w = worker;
            worker = null;
            if (w != null && w != Thread.currentThread()) {
                try {
                    w.join(300);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            state = State.IDLE;
            frames = 0;
        }

        private void applyVolume(SourceDataLine l) {
            try {
                if (l.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl gain = (FloatControl) l.getControl(FloatControl.Type.MASTER_GAIN);
                    float db = volume <= 0.001f ? gain.getMinimum() : (float) (20.0 * Math.log10(volume));
                    db = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
                    gain.setValue(db);
                }
            } catch (Throwable ignored) {
            }
        }

        private void run(Track t, long startMs) {
            SourceDataLine l = null;
            Decoder d = null;
            try {
                byte[] data = load(t, cacheDir, opener);
                if (abort) return;
                d = open(data, t.source);
                AudioFormat fmt = d.format();
                frameRate = Math.max(1, (int) fmt.getFrameRate());
                frameSize = Math.max(1, fmt.getFrameSize());
                durationMs = d.durationMs();
                long skipFrames = startMs * frameRate / 1000L;
                byte[] buf = new byte[8192];
                while (skipFrames > 0) {
                    int want = (int) Math.min(buf.length, skipFrames * frameSize);
                    int n = d.read(buf, 0, want);
                    if (n < 0) break;
                    skipFrames -= n / frameSize;
                    frames += n / frameSize;
                }
                if (abort) return;
                l = AudioSystem.getSourceDataLine(fmt);
                l.open(fmt, 16384);
                decoder = d;
                line = l;
                applyVolume(l);
                l.start();
                paused = false;
                state = State.PLAYING;
                while (!abort) {
                    if (paused) {
                        Thread.sleep(15);
                        continue;
                    }
                    int n = d.read(buf, 0, buf.length);
                    if (n < 0) break;
                    l.write(buf, 0, n);
                    frames += n / frameSize;
                }
                if (!abort) {
                    try {
                        l.drain();
                    } catch (Throwable ignored) {
                    }
                    state = State.IDLE;
                    Runnable r = onEnd;
                    if (r != null) r.run();
                }
            } catch (Throwable e) {
                if (!abort) {
                    error = e.getMessage() == null ? e.toString() : e.getMessage();
                    state = State.IDLE;
                }
            } finally {
                if (line == l) line = null;
                if (decoder == d) decoder = null;
                try {
                    if (l != null) l.close();
                } catch (Throwable ignored) {
                }
                if (d != null) d.close();
            }
        }
    }
}
