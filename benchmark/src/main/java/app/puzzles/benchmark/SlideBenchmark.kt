package app.puzzles.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test

/** Go/no-go criterion 4: 100 ms tile slide at 60 fps. Judge from FrameTimeline jank_type in the trace. */
class SlideBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun slide() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        iterations = 3,
        setupBlock = { pressHome(); startActivityAndWait() },
    ) { device.slideTiles() }
}
