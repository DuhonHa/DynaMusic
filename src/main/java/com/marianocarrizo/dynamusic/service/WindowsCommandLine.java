package com.marianocarrizo.dynamusic.service;

import java.lang.foreign.AddressLayout;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * On Windows the arguments Java receives are converted to the ANSI code page, which turns
 * characters outside it (e.g. Chinese file names) into '?'. This reads the Unicode command line.
 */
public final class WindowsCommandLine {

    private static final long MAX_ARGUMENT_BYTES = 64 * 1024;

    private WindowsCommandLine() {
    }

    public static List<String> unicodeArguments(List<String> received) {
        if (received.isEmpty() || !System.getProperty("os.name", "").startsWith("Windows")) return received;
        try {
            return trailing(read(), received);
        } catch (Throwable e) {
            System.err.println("Unicode command line unavailable: " + e.getMessage());
            return received;
        }
    }

    /** The application arguments are the last ones of the process command line. */
    static List<String> trailing(List<String> commandLine, List<String> received) {
        int start = commandLine.size() - received.size();
        return start < 1 ? received : List.copyOf(commandLine.subList(start, commandLine.size()));
    }

    static List<String> read() throws Throwable {
        Linker linker = Linker.nativeLinker();
        try (Arena arena = Arena.ofConfined()) {
            SymbolLookup kernel32 = SymbolLookup.libraryLookup("kernel32", arena);
            SymbolLookup shell32 = SymbolLookup.libraryLookup("shell32", arena);
            MethodHandle getCommandLine = linker.downcallHandle(kernel32.findOrThrow("GetCommandLineW"),
                    FunctionDescriptor.of(ValueLayout.ADDRESS));
            MethodHandle toArgv = linker.downcallHandle(shell32.findOrThrow("CommandLineToArgvW"),
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            MethodHandle localFree = linker.downcallHandle(kernel32.findOrThrow("LocalFree"),
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));

            MemorySegment count = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment commandLine = (MemorySegment) getCommandLine.invokeExact();
            MemorySegment argv = (MemorySegment) toArgv.invokeExact(commandLine, count);
            if (argv.equals(MemorySegment.NULL)) throw new IllegalStateException("CommandLineToArgvW failed");
            try {
                int size = count.get(ValueLayout.JAVA_INT, 0);
                AddressLayout text = ValueLayout.ADDRESS;
                MemorySegment pointers = argv.reinterpret(text.byteSize() * size);
                List<String> arguments = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    arguments.add(pointers.getAtIndex(text, i)
                            .reinterpret(MAX_ARGUMENT_BYTES)
                            .getString(0, StandardCharsets.UTF_16LE));
                }
                return arguments;
            } finally {
                MemorySegment unused = (MemorySegment) localFree.invokeExact(argv);
            }
        }
    }
}
