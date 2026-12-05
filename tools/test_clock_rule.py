"""Code takes the time from the Clock, never from the system (CLAUDE.md, ADR 0114). Run: python3 -m unittest discover -s tools"""
import glob
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SYSTEM_TIME = re.compile(
    r"\b(?:LocalDate|LocalDateTime|LocalTime|Instant|ZonedDateTime|OffsetDateTime|Year|YearMonth|MonthDay)\.now\("
    r"|System\.currentTimeMillis|Calendar\.getInstance"
)
# The one place that reads the system clock.
CLOCK = "SystemSources.kt"


def main_sources():
    found = []
    for pattern in ("app/src/main", "core/*/src/main", "feature/*/src/main"):
        found += glob.glob(os.path.join(ROOT, pattern, "**", "*.kt"), recursive=True)
    return [p for p in found if os.path.basename(p) != CLOCK]


def reads(paths):
    """`file:line` of every line that reads the system clock."""
    found = []
    for path in paths:
        with open(path, encoding="utf-8") as f:
            found += [f"{os.path.relpath(path, ROOT)}:{n}" for n, line in enumerate(f, 1) if SYSTEM_TIME.search(line)]
    return found


class ClockRuleTest(unittest.TestCase):

    def test_the_rule_looks_at_the_sources(self):
        self.assertGreater(len(main_sources()), 100)

    def test_the_main_sources_take_the_time_from_the_clock(self):
        self.assertEqual([], reads(main_sources()))

    def test_the_screenshot_tour_does_not_depend_on_the_day_of_the_recording(self):
        tour = os.path.join(ROOT, "app/src/test/kotlin/de/oswaldpitscheider/hivedirector/ScreenshotTest.kt")

        self.assertEqual([], reads([tour]))


if __name__ == "__main__":
    unittest.main()
