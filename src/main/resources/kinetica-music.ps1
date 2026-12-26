# Music helper: tells the game how loud your sound is and what song is playing
# it only listens to music players and browsers, never Discord or other voice apps
# nothing gets saved, and this script sends nothing anywhere
# if you turn Lyrics on, the game asks lrclib.net about the song name and artist
# old Windows only gets the overall loudness
param([int]$GamePid)
$ErrorActionPreference = 'Stop'
Add-Type -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Threading;

[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class DeviceEnumeratorClass { }
[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDeviceEnumerator {
    [PreserveSig] int EnumAudioEndpoints(int flow, int mask, out IntPtr devices);
    [PreserveSig] int GetDefaultAudioEndpoint(int flow, int role, out IMMDevice device);
}
[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDevice {
    [PreserveSig] int Activate(ref Guid iid, int context, IntPtr args, [MarshalAs(UnmanagedType.IUnknown)] out object result);
}
[Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionManager2 {
    [PreserveSig] int GetAudioSessionControl(IntPtr guid, int flags, out IntPtr control);
    [PreserveSig] int GetSimpleAudioVolume(IntPtr guid, int flags, out IntPtr volume);
    [PreserveSig] int GetSessionEnumerator(out IAudioSessionEnumerator sessions);
}
[Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionEnumerator {
    [PreserveSig] int GetCount(out int count);
    [PreserveSig] int GetSession(int index, [MarshalAs(UnmanagedType.IUnknown)] out object session);
}
[Guid("BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioSessionControl2 {
    [PreserveSig] int GetState(out int state);
    [PreserveSig] int GetDisplayName(out IntPtr name);
    [PreserveSig] int SetDisplayName(IntPtr name, IntPtr context);
    [PreserveSig] int GetIconPath(out IntPtr path);
    [PreserveSig] int SetIconPath(IntPtr path, IntPtr context);
    [PreserveSig] int GetGroupingParam(out Guid grouping);
    [PreserveSig] int SetGroupingParam(IntPtr grouping, IntPtr context);
    [PreserveSig] int RegisterAudioSessionNotification(IntPtr events);
    [PreserveSig] int UnregisterAudioSessionNotification(IntPtr events);
    [PreserveSig] int GetSessionIdentifier(out IntPtr id);
    [PreserveSig] int GetSessionInstanceIdentifier(out IntPtr id);
    [PreserveSig] int GetProcessId(out uint pid);
}
[Guid("C02216F6-8C67-4B5B-9D00-D008E73E0064"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioMeterInformation { [PreserveSig] int GetPeakValue(out float peak); }

public static class KineticaMeter {
    static List<IAudioMeterInformation> meters = new List<IAudioMeterInformation>();
    // only these are ever listened to, add your player here (process name, lowercase, no .exe)
    static string[] players = { "spotify", "applemusic", "itunes", "tidal", "deezer", "amazon music", "youtube music",
        "vlc", "foobar2000", "aimp", "musicbee", "winamp", "wmplayer", "microsoft.media.player" };
    static string[] browsers = { "chrome", "msedge", "firefox", "opera", "brave", "vivaldi", "zen" };
    public static int Target;          // the app being listened to, 0 means none yet
    static int Rank(int pid) {
        try {
            string name = Process.GetProcessById(pid).ProcessName.ToLower();
            if (Array.IndexOf(players, name) >= 0) return 2;
            if (Array.IndexOf(browsers, name) >= 0) return 1;
        } catch { }
        return 0;
    }
    public static void Refresh(int gamePid) {
        var found = new List<IAudioMeterInformation>();
        int best = 0, bestScore = 0; bool stillThere = false;
        var all = (IMMDeviceEnumerator)(new DeviceEnumeratorClass());
        IMMDevice device;
        if (all.GetDefaultAudioEndpoint(0, 1, out device) != 0) { meters = found; return; }
        Guid iid = typeof(IAudioSessionManager2).GUID; object o;
        Marshal.ThrowExceptionForHR(device.Activate(ref iid, 23, IntPtr.Zero, out o));
        IAudioSessionEnumerator sessions; int count;
        Marshal.ThrowExceptionForHR(((IAudioSessionManager2)o).GetSessionEnumerator(out sessions));
        sessions.GetCount(out count);
        for (int i = 0; i < count; i++) {
            object s; if (sessions.GetSession(i, out s) != 0) continue;
            uint pid; ((IAudioSessionControl2)s).GetProcessId(out pid);
            if (pid == 0 || pid == gamePid) continue;          // skip system sounds and Minecraft
            int rank = Rank((int)pid);
            if (rank == 0) continue;                           // Discord, calls and games end up here
            var meter = (IAudioMeterInformation)s;
            found.Add(meter);
            if ((int)pid == Target) stillThere = true;
            float level;
            if (meter.GetPeakValue(out level) != 0 || level < 0.001f) continue;
            // music players beat browsers, and a tie stays on the current app
            int score = rank * 2 + ((int)pid == Target ? 1 : 0);
            if (score > bestScore) { bestScore = score; best = (int)pid; }
        }
        meters = found;
        if (best != 0) Target = best;
        else if (!stillThere) Target = 0;
    }
    public static float Peak() {
        float max = 0, p;
        foreach (var m in meters) if (m.GetPeakValue(out p) == 0 && p > max) max = p;
        return max;
    }
}

// splits your sound into overall, kick, snare and hat
public class KineticaBands {
    class Filter {
        double b0, b1, b2, a1, a2, x1, x2, y1, y2;
        public Filter(double hz, bool high) {
            double w = 2 * Math.PI * hz / 44100, c = Math.Cos(w), al = Math.Sin(w) / 1.414, a0 = 1 + al;
            b0 = (high ? 1 + c : 1 - c) / 2 / a0; b1 = (high ? -(1 + c) : 1 - c) / a0; b2 = b0;
            a1 = -2 * c / a0; a2 = (1 - al) / a0;
        }
        public double Run(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y; return y;
        }
    }
    Filter kickA, kickB, snareLow, snareHigh, hatA, hatB;
    double[] sum = new double[4]; int count;
    public KineticaBands() {
        kickA = new Filter(120, false); kickB = new Filter(120, false);
        snareLow = new Filter(1500, true); snareHigh = new Filter(4000, false);
        hatA = new Filter(8000, true); hatB = new Filter(8000, true);
    }
    public void Add(double x, System.Text.StringBuilder output) {
        double k = kickB.Run(kickA.Run(x)), s = snareHigh.Run(snareLow.Run(x)), h = hatB.Run(hatA.Run(x));
        sum[0] += x * x; sum[1] += k * k; sum[2] += s * s; sum[3] += h * h;
        if (++count < 441) return;
        output.Append("B");
        for (int i = 0; i < 4; i++) {
            output.Append(' ').Append(Math.Sqrt(sum[i] / count).ToString("0.#####", System.Globalization.CultureInfo.InvariantCulture));
            sum[i] = 0;
        }
        output.Append('\n'); count = 0;
    }
}

[StructLayout(LayoutKind.Sequential)] struct ActivationParams { public int Type; public int Pid; public int Mode; }
[StructLayout(LayoutKind.Sequential)] struct BlobVariant { public ushort vt, r1, r2, r3; public uint size; public IntPtr data; }
[StructLayout(LayoutKind.Sequential, Pack = 1)] struct WaveFormat {
    public ushort tag, channels; public uint rate, bytesPerSecond; public ushort align, bits, extra;
}
[ComImport, Guid("72A22D78-CDE4-431D-B8CC-843A71199B6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IActivateOperation {
    [PreserveSig] int GetActivateResult(out int result, [MarshalAs(UnmanagedType.IUnknown)] out object client);
}
[ComVisible(true), Guid("41D949AB-9862-444A-80F6-C261334DA5EB"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
public interface IActivateHandler { void ActivateCompleted(IntPtr operation); }
[ComVisible(true), Guid("94EA2B94-E9CC-49E0-C0FF-EE64CA8F5B90"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
public interface IAgile { }
[ComVisible(true), ClassInterface(ClassInterfaceType.None)]
public class ActivateHandler : IActivateHandler, IAgile {
    public ManualResetEvent Done = new ManualResetEvent(false);
    public void ActivateCompleted(IntPtr operation) { Done.Set(); }
}
[Guid("1CB9AD4C-DBFA-4C32-B178-C2F568A703B2"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioClient {
    [PreserveSig] int Initialize(int mode, uint flags, long duration, long period, ref WaveFormat format, IntPtr session);
    [PreserveSig] int GetBufferSize(out uint frames);
    [PreserveSig] int GetStreamLatency(out long latency);
    [PreserveSig] int GetCurrentPadding(out uint frames);
    [PreserveSig] int IsFormatSupported(int mode, IntPtr format, IntPtr closest);
    [PreserveSig] int GetMixFormat(out IntPtr format);
    [PreserveSig] int GetDevicePeriod(out long normal, out long minimum);
    [PreserveSig] int Start();
    [PreserveSig] int Stop();
    [PreserveSig] int Reset();
    [PreserveSig] int SetEventHandle(IntPtr handle);
    [PreserveSig] int GetService(ref Guid iid, [MarshalAs(UnmanagedType.IUnknown)] out object service);
}
[Guid("C8ADBD64-E71E-48A0-A4DE-185C395CD317"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioCaptureClient {
    [PreserveSig] int GetBuffer(out IntPtr data, out uint frames, out uint flags, out ulong position, out ulong time);
    [PreserveSig] int ReleaseBuffer(uint frames);
    [PreserveSig] int GetNextPacketSize(out uint frames);
}

// hears one app only, needs Windows 10 2004 or newer
public static class KineticaCapture {
    [DllImport("Mmdevapi.dll")] static extern int ActivateAudioInterfaceAsync([MarshalAs(UnmanagedType.LPWStr)] string path,
        ref Guid iid, ref BlobVariant args, IActivateHandler handler, out IntPtr operation);
    static IAudioClient client; static IAudioCaptureClient capture;
    static AutoResetEvent ready = new AutoResetEvent(false);
    static KineticaBands bands = new KineticaBands();

    public static void Stop() {
        if (client != null) { client.Stop(); Marshal.ReleaseComObject(client); }
        client = null; capture = null;
    }

    public static void Start(int appPid) {
        Stop();
        var p = new ActivationParams { Type = 1, Pid = appPid, Mode = 0 };     // 0 means only this app
        IntPtr memory = Marshal.AllocHGlobal(Marshal.SizeOf(typeof(ActivationParams)));
        Marshal.StructureToPtr(p, memory, false);
        var args = new BlobVariant { vt = 65, size = 12, data = memory };
        var handler = new ActivateHandler();
        Guid iid = typeof(IAudioClient).GUID; IntPtr pointer;
        Marshal.ThrowExceptionForHR(ActivateAudioInterfaceAsync("VAD\\Process_Loopback", ref iid, ref args, handler, out pointer));
        if (!handler.Done.WaitOne(3000)) throw new Exception("audio activation timed out");
        var operation = (IActivateOperation)Marshal.GetObjectForIUnknown(pointer);
        int result; object o;
        Marshal.ThrowExceptionForHR(operation.GetActivateResult(out result, out o));
        Marshal.ThrowExceptionForHR(result);
        client = (IAudioClient)o;
        var f = new WaveFormat { tag = 1, channels = 2, rate = 44100, bytesPerSecond = 176400, align = 4, bits = 16 };
        // record what plays, wake us when there's sound, use our format
        Marshal.ThrowExceptionForHR(client.Initialize(0, 0x80060000, 2000000, 0, ref f, IntPtr.Zero));
        Marshal.ThrowExceptionForHR(client.SetEventHandle(ready.SafeWaitHandle.DangerousGetHandle()));
        Guid service = typeof(IAudioCaptureClient).GUID; object c;
        Marshal.ThrowExceptionForHR(client.GetService(ref service, out c));
        capture = (IAudioCaptureClient)c;
        Marshal.ThrowExceptionForHR(client.Start());
    }

    public static string Read() {
        var output = new System.Text.StringBuilder();
        ready.WaitOne(30);
        uint next;
        Marshal.ThrowExceptionForHR(capture.GetNextPacketSize(out next));
        if (next == 0) return "B 0 0 0 0\n";
        while (next > 0) {
            IntPtr data; uint frames, flags; ulong position, time;
            Marshal.ThrowExceptionForHR(capture.GetBuffer(out data, out frames, out flags, out position, out time));
            short[] samples = new short[frames * 2];
            if ((flags & 2) == 0) Marshal.Copy(data, samples, 0, samples.Length);     // 2 means silence
            capture.ReleaseBuffer(frames);
            for (int i = 0; i < samples.Length; i += 2) bands.Add((samples[i] + samples[i + 1]) / 65536.0, output);
            Marshal.ThrowExceptionForHR(capture.GetNextPacketSize(out next));
        }
        return output.ToString();
    }
}
'@

# song title needs Windows 10 1809 or newer, beats work without it
$manager = $null
try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
    function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); if ($t.Wait(500)) { $t.Result } }
    $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
    $infoType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
    $manager = Await ($managerType::RequestAsync()) $managerType
} catch { }

# listening to one app needs Windows 10 2004 or newer, older ones only get loudness
$supported = [Environment]::OSVersion.Version.Build -ge 19041
$listening = 0          # process id being recorded
$clock = [Diagnostics.Stopwatch]::StartNew()
$next = 0
$nextSpot = 0

# tells the game where you are in the song, for lyrics
function Text($value) { if ($value) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($value)) } else { '-' } }
$artist = ''; $track = ''
while ($true) {
    if ($clock.ElapsedMilliseconds -ge $nextSpot) {
        $nextSpot = $clock.ElapsedMilliseconds + 500
        try {
            $session = $manager.GetCurrentSession()
            if ($session) {
                $line = $session.GetTimelineProperties()
                $playing = [string]$session.GetPlaybackInfo().PlaybackStatus -eq 'Playing'
                $at = $line.Position.TotalMilliseconds
                # players only report now and then, so add the time since
                $age = ([DateTimeOffset]::UtcNow - $line.LastUpdatedTime).TotalMilliseconds
                if ($playing -and $line.LastUpdatedTime.Year -gt 2000 -and $age -gt 0) { $at += $age }
                # built first, commas inside WriteLine( ) would split it up
                $spot = 'P {0} {1} {2} {3} {4}' -f [long]$at, [long]($line.EndTime - $line.StartTime).TotalMilliseconds,
                    [int]$playing, (Text $artist), (Text $track)
                [Console]::Out.WriteLine($spot)
            }
        } catch { }
    }
    if ($clock.ElapsedMilliseconds -ge $next) {
        $next = $clock.ElapsedMilliseconds + 2000
        if (-not (Get-Process -Id $GamePid -ErrorAction SilentlyContinue)) { break }
        try { [KineticaMeter]::Refresh($GamePid) } catch { [Console]::Out.WriteLine('E audio meter failed') }
        $target = [KineticaMeter]::Target
        if ($supported -and $target -ne $listening) {
            $listening = 0
            try {
                if ($target) { [KineticaCapture]::Start($target); $listening = $target }
                else { [KineticaCapture]::Stop() }
            } catch { }      # tries again in 2 seconds
        }
        $title = ''; $artist = ''; $track = ''
        try {
            $session = $manager.GetCurrentSession()
            if ($session) {
                $info = Await ($session.TryGetMediaPropertiesAsync()) $infoType
                if ($info.Title) { $track = $info.Title; $artist = $info.Artist; $title = $info.Title; if ($info.Artist) { $title = $info.Artist + ' - ' + $title } }
            }
        } catch { }
        [Console]::Out.WriteLine('T ' + [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($title)))
    }
    if ($listening) {
        try { [Console]::Out.Write([KineticaCapture]::Read()) } catch { $listening = 0 }   # try again next round
    } elseif ($supported) {
        [Console]::Out.WriteLine('B 0 0 0 0')
        Start-Sleep -Milliseconds 30
    } else {
        $level = 0
        try { $level = [KineticaMeter]::Peak() } catch { }
        [Console]::Out.WriteLine('L ' + $level.ToString([Globalization.CultureInfo]::InvariantCulture))
        Start-Sleep -Milliseconds 20
    }
    [Console]::Out.Flush()
}
