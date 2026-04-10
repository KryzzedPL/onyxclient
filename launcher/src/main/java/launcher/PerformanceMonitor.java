package launcher;

import java.lang.management.*;
import java.util.*;

public class PerformanceMonitor {

    private static final int HISTORY = 60;
    private static final List<Double> cpuHistory = new ArrayList<>();
    private static final List<Long>   ramHistory = new ArrayList<>();
    private static final Runtime runtime = Runtime.getRuntime();

    public static void sample() {
        double cpu = getCpuLoad();
        long ramUsed = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;

        cpuHistory.add(cpu);
        ramHistory.add(ramUsed);
        if (cpuHistory.size() > HISTORY) cpuHistory.remove(0);
        if (ramHistory.size() > HISTORY) ramHistory.remove(0);
    }

    private static double getCpuLoad() {
        try {
            OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            if (os == null) return 0;
            // Try com.sun.management.OperatingSystemMXBean methods via reflection
            for (String methodName : new String[]{"getCpuLoad", "getSystemCpuLoad", "getProcessCpuLoad"}) {
                try {
                    java.lang.reflect.Method m = os.getClass().getMethod(methodName);
                    m.setAccessible(true);
                    Object result = m.invoke(os);
                    if (result instanceof Double d && d >= 0) return d * 100;
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        return 0;
    }

    public static List<Double> getCpuHistory() { return Collections.unmodifiableList(cpuHistory); }
    public static List<Long>   getRamHistory()  { return Collections.unmodifiableList(ramHistory); }
    public static double getCurrentCpu() { return cpuHistory.isEmpty() ? 0 : cpuHistory.get(cpuHistory.size()-1); }
    public static long   getCurrentRam() { return ramHistory.isEmpty()  ? 0 : ramHistory.get(ramHistory.size()-1); }
    public static long   getTotalRam()   { return runtime.maxMemory() / 1024 / 1024; }
}
