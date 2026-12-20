# Studymate

## Automated tests

From the repository root, install the Python dependencies and run the testing
agent:

```powershell
py -m pip install -r .\studymate-backend\requirements.txt
py .\studymate-backend\testing_agent.py
```

The agent scans `studymate-backend`, generates tests for modules without an
existing test file, runs backend unit and API system tests with branch coverage,
maps system-test scenarios to use cases, and writes reports to `reports\agent`.
Set `GROQ_API_KEY` in `studymate-backend\.env` (or the repository-root `.env`)
to enable AI test generation. Without a key, generation is reported as
incomplete rather than replaced with skipped placeholder tests.

To run existing unit tests without requesting test generation:

```powershell
py .\studymate-backend\testing_agent.py --no-generate
```

The system suite uses FastAPI's in-process test client and fake MongoDB
collections; it does not call production services. To run it independently:

```powershell
py -m pytest .\tests\system -q
```

Android unit tests and Compose UI system tests can also be run with JaCoCo
coverage. This requires a Gradle wrapper in the frontend project or `gradle`
on `PATH`, plus a connected emulator or device:

```powershell
py .\studymate-backend\testing_agent.py --run-android
```

The optional Android run executes `testDebugUnitTestCoverage` and
`connectedDebugAndroidTestCoverage`. The latter runs the six Compose UI
scenarios without logging in to or calling the production API. The report
includes unit/API/UI test results, API functional coverage against the use-case
map, and separate coverage artifacts. Because the supplied specification does
not number its use cases, the map treats its first six use cases in document
order as UC01–UC06. The current API scenarios cover those six of fourteen;
uncovered cases are shown rather than counted as complete.

