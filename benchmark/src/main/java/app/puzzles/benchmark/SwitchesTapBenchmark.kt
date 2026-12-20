package app.puzzles.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test

/** Frame time of tapping switches on the real Switches board. Judge from FrameTimeline jank_type in the trace. */
class SwitchesTapBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun taps() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        iterations = 5,
        setupBlock = { pressHome(); startActivityAndWait(); device.openSwitches() },
    ) { device.switchesTaps() }
}
