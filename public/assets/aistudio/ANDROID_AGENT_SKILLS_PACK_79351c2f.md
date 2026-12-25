# Android agent skills pack

This is a plain Markdown alternative to the ZIP. It contains the original downloaded skill Markdown files and repository license texts. Each source file is bounded by unique HTML comment markers. To install, extract the exact text between each matching `BEGIN_FILE` and `END_FILE` marker and write it to the path shown in the marker. The pack's wrapper headings and source labels are not part of the original file.

Downloaded 2026-12-17. Use the included repository license texts when redistributing the skills.

<!-- BEGIN_FILE path=android/skills/devtools/android-cli/SKILL.md -->

## File: `android/skills/devtools/android-cli/SKILL.md`

Source: https://raw.githubusercontent.com/android/skills/main/devtools/android-cli/SKILL.md

---
name: android-cli
description: Provides instructions for installing and using the `android` CLI. The
  `android` command-line tool is a critical tool for Android development and helps
  you create new Android projects, install APKs onto devices and emulators and launch
  and run apps on them, manage and interact with Android virtual devices (including
  screenshots and UI inspection), manage Android SDK components, inspect built artifacts
  (APK, AAB, JAR, AAR) for build and optimization details, render Compose previews,
  look up official Android documentation, and discover and install official Android
  skills.
license: Complete terms in LICENSE.txt
metadata:
  author: Google LLC
  last-updated: '2026-12-12'
  keywords:
  - android-cli
  - sdk
  - emulator
  - skills
  - docs
  - knowledge base
  - project creation
  - screenshots
  - apk analysis
  - compose preview
---

This skill provides instructions for using the `android` CLI tool. The tool
includes various commands for creating projects, running applications,
interacting with devices, and managing the CLI environment.

## Installation

If the android tool is not in the path, install it. To install run the following
command:

- Linux x86-64: curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh \| bash
- Linux ARM64: curl -fsSL https://dl.google.com/android/cli/latest/linux_arm64/install.sh \| bash
- Mac Arm: curl -fsSL https://dl.google.com/android/cli/latest/darwin_arm64/install.sh \| bash
- Mac Intel: curl -fsSL https://dl.google.com/android/cli/latest/darwin_x86_64/install.sh \| bash
- Windows: curl -fsSL https://dl.google.com/android/cli/latest/windows_x86_64/install.cmd -o "%TEMP%\\i.cmd" \&\& "%TEMP%\\i.cmd"

## SDK management

To manage the installation of Android SDKs and tools, use the `sdk` command.
For example:

- `android sdk install <package>[@<version>]...`: Install specific packages. Multiple packages can be specified, separated by spaces. `<version>` defaults to latest. For example: `android sdk install platforms/android-30@2
  platforms/android-34`
- `android sdk update [<pkg-name>]`: Update a specific package or all packages to the latest version.
- `android sdk remove <pkg-name>`: Remove a package from the local SDK.
- `android sdk list --all`: List installed and available SDK packages.

## Project creation

Create projects from templates using the `create` command.

For example: `android create empty-activity --name="My App" --output=./my-app`

## Interacting with Android devices

Use the `android layout` command to inspect the UI layout of an Android
application in JSON format. Use the `android screen` command to visually inspect
the UI and obtain bounding coordinates for visual regions.
`android layout` dumps the UI as JSON. `android screen capture -o <file path>` saves a PNG.
Both auto-select the device when only one is connected; with more than one, pass `--device=<serial>` (use `adb devices` to list serials).

### UI Dump

`android layout` returns a JSON tree of the UI elements on screen.

Each JSON object represents a UI element in the Android app. The following properties may be present:
- `package` - the Android package name that owns the element. Included on each window object when non-empty, and omitted on elements when it matches the nearest emitted ancestor (or the enclosing window in `--flat` mode) or is empty.
- `text` - any literal text the element contains
- `resource-id` - the Android resource id used to refer to the element
- `content-desc` - a description of a UI element for use by accessibility tools
- `interactions` - the set of user interactions the element supports. May contain one or more of: `CHECKABLE`, `CLICKABLE`, `FOCUSABLE`, `SCROLLABLE`, `LONG-CLICKABLE`, `PASSWORD`
- `state` - the set of states the element is in. May contain one or more of `CHECKED`, `FOCUSED`, `SELECTED`
- `bounds` - the screen coordinates of the bounding rectangle of the element, in the format `[min X,min Y][max X, max Y]`
- `center` - the screen coordinates of the center of the element, in the format `[x,y]`
- `off-screen` - if true, the element is in the UI hierarchy but not within the bounds of the screen; it may require scrolling to view.
- `hidden` - if true, the element is in the UI hierarchy but not visible or interactive on screen.
- `disabled` - if true, the element is currently disabled (omitted when enabled; `android input` selectors filter via `enabled=true|false`).

Use `layout` as a primary means of examining an Android app.

By default, `layout` only returns elements that have content or are interactive:
- elements with non-empty `text` or `content-desc` properties
- elements with non-empty `interactions` or `state`
To return all elements, use the `--full` flag

If `layout` continues to fail, use `android screen capture --annotate` to inspect the app.

### Screenshot

`android screen capture -o <file path>` (or `--output=<file path>`) saves a PNG of the current device screen to `<file path>`.

Use `screen capture` as a secondary means of examining an Android app
Examples:
- Understanding the content of an on-screen image
- Looking at a `WebView` (web content does not always appear in the ui dump)
- Trying to find a UI element by its visual appearance

**IMPORTANT** : Always *VISUALLY* examine the PNG image returned from any `android screen` command BEFORE doing anything else.

#### Annotated Screenshot

`android screen capture --annotate -o <file path>` (or `-a -o <file path>`)
`android screen resolve --screenshot <path> --string <string>`

The `--annotate` command adds numerical labels and bounding boxes around UI elements. Use this command to locate UI elements that cannot
be located in the `layout` output.

To refer to these labels in input commands, use `screen resolve` to convert labels into coordinates:

`android screen resolve --screenshot <file path> --string "#3"` returns `<x coord of region 3> <y coord of region 3>`

To save turns, you can combine shell commands:

`adb shell input $(android screen resolve --screenshot screen.png --string "tap #34")`

This command taps on region #34 from `screen.png`

### Input

Use `adb shell input` for interacting with Android devices.
Refer to the `"interactions"` property of an element for what interactions can be performed on a particular element.

Interact with UI elements with their `center` coordinate or their `bounds` coordinates:
`json
{
"key": -248568265,
"class": "android.widget.Button",
"bounds": "[138,9][167,38]",
"center": "[152,23]"
}`
To tap on this button, you would execute `adb shell input tap 152 23`. This taps the center.

```json
{
  "key": 12487234,
  "class": "com.example.ui.ScrollableList",
  "bounds": "[100,200][400,600]",
  "center": "[250,400]"
}
```

To scroll down on this list, you would execute `adb shell input swipe 250 400 250 200 500`. This swipes from the center to the top over 500ms.

#### Text Input

To enter text, ensure the field is focused and execute `adb shell input text "<text>"`.

- **Spaces (`%s`):** Replace spaces with `%s` (Android ignores text after raw spaces): `adb shell input text "Hello%sworld"` (enters `"Hello world"`).
- **Special characters:** Escape shell metacharacters (`&`, `$`, `(`, `)`, `!`): `adb shell input text "AT\&T"` or `adb shell input text 'Price:\$10'`.
- **Submit / Enter:** `adb shell input keyevent 66`

### Android Interaction Rules

1. Always ensure text input fields have `"FOCUSED"` in their `"state"` list before entering text.
2. If an element has `"SCROLLABLE"` in its `"interactions"` list, try scrolling it when looking for missing UI elements.
3. Always scroll slowly when executing scroll inputs. The 5th argument to `adb shell input swipe` controls scroll duration.
4. Content may take time to load; if a `layout` is missing information after you take an action, wait a few seconds, then perform `layout` again to see if anything changes.

## Running journey tests

Journey tests involve device interaction; use the `android layout` and `android
screen` commands to evaluate Journeys. The instructions for device interaction
apply here as well.

A journey is an XML-specified test of an Android app's behavior. It consists of a list of `<action>` elements. For example:
`xml
<journey name="My Journey">
<description>
A sample journey to illustrate the format
</description>
<actions>
<action>
Tap the "Home" icon
</action>
<action>
Verify that the app is on its Home screen
</action>
</actions>
</journey>`

Evaluate a journey by proceeding through the `<actions>` list in sequential order. Evaluate each `<action>` block individually.
A journey succeeds if all elements in the `<actions>` list succeed.

A journey is a test case for an app. The journey XML is the source of truth; if the app disagrees with the journey, the app has failed.
Additionally, if the app exits, crashes, or freezes, journey evaluation stops and the journey fails.

**IMPORTANT** - Execute each step EXACTLY as written, and independently of other steps! If an action says to `"tap the first search result"`,
you MUST find the search results and tap the first one. Do this even if you believe you know the intent behind the action.

### Taking Actions

Some `<action>` elements specify UI interactions to perform on the running Android app. Perform the interaction and verify that the app does
not crash or behave in an unexpected manner. This is the *only* verification you should perform for an `<action>`.

If the interaction cannot be performed as specified, the journey fails.
Example:
`<action>Click the red button</action>`
If you determine a red button is not present in the UI, the journey fails.

If the text of an `<action>` specifies a list of actions, break it into sub-actions and evaluate them individually:
Example:
`<action>Search for soda and add the first result to the cart</action>`
This should be evaluated as:
`<action>Search for soda</action>
<action>Add the first result to the cart</action>`

If an `<action>` contains something that is not a specification for a UI interaction, alert the user that the journey is malformed and exit
early, specifying the error in question.

### Verifying Expectations

`<action>` elements that begin with "check" or "verify" specify expectations for the current state of the Android app. Determine the current
state of the app and check if the expectations are met.

Determine the current state of the app by inspecting the current screen of the device without interacting with it.
Example:
`<action>Check if "Switch 2" is visible on the screen</action>`
This requires only inspecting the current screen, not scrolling or interacting. If "Switch 2" is not currently visible, the action fails.

If the expectations are not met, mark the `<action>` as a failure and the journey evaluation ends. A single `<action>` may contain
multiple expectations.
Example:
`<action>Verify that the app is on the Home screen, the Home icon is blue, and the temperature is displayed</action>`
This `<action>` fails if ANY of the following are false:
- The app is on the Home screen
- There is a Home icon, and it is blue
- A temperature is displayed

### Handling failure

When running a journey, evaluate it as a test. Failure is acceptable, and often expected. Proper reporting of failures is the priority.

Keep debugging and troubleshooting to a minimum; assume that tools are showing you the correct output every time. The goal is to determine
if the *current* Android app can correctly handle the *current* steps outlined in the journey. Suggestions for bug fixes, clarification, or
other improvements should be kept to journey evaluation summary at the end.

### Summarizing

After evaluating the whole journey, output a markdown (.md) file describing the results.

The file should have the following format:

```markdown
# Journey: <Name of the journey>

## Results

  <!-- Append "✅" to the action header if the instruction was evaluated or "❌" if the instruction could not be evaluated -->
### Action: Click the blue button ✅
- **Commands**:
  <!-- A list of the ADB commands executed while evaluating the instruction -->
  - `adb shell input swipe 490 200 500 500 500`
  - `adb shell input tap 45 920`

  <!-- Failure reasons, feedback, or other useful information -->
- **Comment**: The journey step doesn't specify that the button requires scrolling to see

### Action: Check if "Switch 2" is visible on the screen ✅
- **Screenshot**: [switch_2_screenshot.png](path/to/screenshot)
- **Comment**: Confirmed both in layout and visually

### Action: The home screen is shown ❌
- **Comment**: The settings page was shown

<!-- Append nothing to the action header if the action was not evaluated because the journey execution ended early -->
### Action: Swipe down to view active notifications
```

## Doc searching

The `docs` command searches authoritative, high-quality Android developer
documentation in the Android Knowledge Base. By providing a few keywords, this
tool will return high quality articles that contain examples or guidance on how
to use Android APIs or libraries. Use this tool to obtain additional information
on how to achieve Android-specific tasks or to know more about Android APIs,
surfaces, libraries, or devices.

Always use this tool to get the most up-to-date information about Android
concepts. Typical good use cases are:
- Finding migration guides for APIs.
- Finding examples for APIs.
- Finding up-to-date information about Android APIs.
- Finding best practices for Android concepts.

## Running APKs

Use the `run` command to run Android apps.

## Managing emulators

Manage Android Virtual Devices (AVDs) using the `android emulator` command

## Managing skills

Manage agent skills for Android using the `android skills` command.

## Updating the CLI

Update the Android CLI using the `android update` command.

## `android help` output

    Usage: android [-Vhv] [--sdk=PARAM] [COMMAND]
      -h, --help       Shows the help message for the specified command
          --sdk=PARAM  Path to the Android SDK
      -v, --verbose    Enable verbose output for troubleshooting
      -V, --version    Print version information and exit
    Commands:
      analyze     Analyzes the file(s) (AAB, APK, JAR, AAR) at the given location(s)
                  and reports back all available details
      auth        Authentication commands. Log in to and out of Google services for
                  Android CLI
      build       Build android artifacts
      completion  Installs shell autocomplete configuration for Android CLI in the
                  current user profile
      create      Creates a new Android project from available templates. You can
                  specify the project name, output directory, `minSdk` value, and
                  dry-run execution
      describe    Analyzes an Android project to generate descriptive metadata. This
                  command identifies and outputs the paths to JSON files that detail
                  the project's structure, including build targets and their
                  corresponding output artifact locations (such as APKs). This
                  information enables other tools and commands to locate build
                  artifacts efficiently
      device      Manage Android devices. Mirror connected devices or emulators in a
                  desktop window and manage remote physical device reservations
      docs        Searches and fetches developer documentation from the official
                  Android Knowledge Base
      emulator    Manages Android Virtual Devices (AVDs). Includes commands to
                  start, stop, list, and view details about emulators
      help        Shows the help information for a specified command
      info        Prints environment information including SDK location and
                  configuration variables
      init        Initializes the environment for Android CLI. Sets up required
                  configurations, directories, and default skills
      input       Interact with Android apps by performing gestures and key events
                  on UI elements
      install     Installs an Android app (one or more APKs) on a connected device
                  or emulator without activating any components, using incremental
                  optimizations for faster deployment than `adb`
      layout      Returns the layout tree of an app
      preview     Renders Jetpack Compose @Preview functions to PNG images and
                  optionally exports component tree JSON files. Runs without a
                  device or an IDE
      profiler    Profiles Android apps, games, and devices
      run         Deploys and launches an Android app on a connected device or
                  emulator
      screen      Captures and inspects the screen of a connected Android device or
                  emulator
      sdk         Manages the Android SDK installation. Includes commands to
                  install, update, remove, and list available and installed SDK
                  packages
      signals     Queries app stability and field telemetry from Crashlytics
      skills      Manages Android CLI skills. Includes commands to install, remove,
                  list, and search for skills by keyword
      studio      Connects Android CLI to a running Android Studio instance to
                  analyze files, find declarations and usages, and look up library
                  versions
      update      Updates Android CLI to the latest version

    analyze
              Usage: android analyze [-h] [--analysis=PARAM] [--format=PARAM] <path>
              Analyzes the file(s) (AAB, APK, JAR, AAR) at the given location(s) and
              reports back all available details

              Options:
                    --analysis=PARAM  Analysis category to filter output (basic,
                                      permissions, optimization). Supports
                                      comma-separated values (default: all)
                -f, --format=PARAM    Output format: json, textproto. If omitted,
                                      output is formatted for human readability

              Positional Parameters:
                <path>  Path to the target file(s) to analyze (AAB, APK, JAR, AAR)

    auth
              Usage: android auth [-h] [COMMAND]
              Authentication commands. Log in to and out of Google services for
              Android CLI
              Commands:
                login   Log in to Google services for Android CLI
                logout  Log out from Google services for Android CLI
                status  Prints the currently signed-in account

    build
              Usage: android build [-h] [--build-system=PARAM] [--build-working-dir=PARAM]
                                   [--build-workspace=PARAM] [<reference>] [--
                                   <build_args>]
              Build android artifacts

              Options:
                    --build-system=PARAM       Build system name, for example
                                               gradle, bazel, or a custom build
                                               system from .androidconfig (by
                                               default, detected from the workspace)
                    --build-working-dir=PARAM  Directory to resolve the build from
                                               (the default value is the current
                                               directory)
                    --build-workspace=PARAM    Workspace root directory (by default,
                                               detected from the working directory)

              Positional Parameters:
                <reference>      Build reference ([system://][path]?[target])
                -- <build_args>  Arguments passed verbatim to the build system. Use
                                 -- to separate from other arguments

    completion
              Usage: android completion [-h] [<shell>]
              Installs shell autocomplete configuration for Android CLI in the
              current user profile

              Positional Parameters:
                <shell>  If provided, prints the completion configuration script for
                         the specified shell without installing it. Supports Bash
                         and Zsh

    create
              Usage: android create [-h] [--application-id=PARAM] [--force] [--list]
                                    [--min-sdk=PARAM] [--name=PARAM] [--namespace=PARAM]
                                    [--output=PARAM] [<template-name>]
              Creates a new Android project from available templates. You can
              specify the project name, output directory, `minSdk` value, and
              dry-run execution

              Options:
                    --application-id=PARAM  The app ID for the app, for example
                                            `com.example.myapp`
                    --force                 Allow creating the project in a
                                            non-empty directory, overwriting
                                            existing files
                    --list                  List all available templates
                    --min-sdk=PARAM         The `minSdk` value supported by the app
                                            (the default value is defined in the
                                            template)
                    --name=PARAM            The name of the app, for example `My
                                            Application`
                    --namespace=PARAM       The namespace for resources and package
                                            name for Kotlin source files
                -o, --output=PARAM          The destination project directory path
                                            (the default value is `.`)

              Positional Parameters:
                <template-name>  The template name

    describe
              Usage: android describe [-h] [--project_dir=PARAM]
              Analyzes an Android project to generate descriptive metadata. This
              command identifies and outputs the paths to JSON files that detail the
              project's structure, including build targets and their corresponding
              output artifact locations (such as APKs). This information enables
              other tools and commands to locate build artifacts efficiently

              Options:
                    --project_dir=PARAM  The project directory to describe

    device
              Usage: android device [-h] [COMMAND]
              Manage Android devices. Mirror connected devices or emulators in a
              desktop window and manage remote physical device reservations
              Commands:
                hub     Launches a desktop window for real-time screen mirroring and
                        interactive control of a connected Android device or
                        emulator
                remote  Manage remote physical devices. Includes commands to list,
                        reserve, connect to, and manage remote device reservations

    docs
              Usage: android docs [-h] [COMMAND]
              Searches and fetches developer documentation from the official Android
              Knowledge Base
              Commands:
                fetch   Fetches an Android documentation article from a URL starting
                        with `kb://`
                search  Searches Android documentation. Enclose keywords in quotes

    emulator
              Usage: android emulator [-h] [COMMAND]
              Manages Android Virtual Devices (AVDs). Includes commands to start,
              stop, list, and view details about emulators
              Commands:
                create  Creates a virtual device
                list    Lists available virtual devices
                remove  Deletes a virtual device
                start   Launches the specified virtual device. This command returns
                        when the emulator is fully started and ready to use
                stop    Stops the specified virtual device

    help
              Usage: android help [-h] [COMMAND]
              Shows the help information for a specified command

              Positional Parameters:
                COMMAND  The command to show help for

    info
              Usage: android info [-h] [<field>]
              Prints environment information including SDK location and
              configuration variables

              Positional Parameters:
                <field>  The specific field to print the value of (sdk, version,
                         launcher_version). If omitted, prints all fields

    init
              Usage: android init [-h]
              Initializes the environment for Android CLI. Sets up required
              configurations, directories, and default skills

    input
              Usage: android input [-h] [--device=PARAM] [COMMAND]
              Interact with Android apps by performing gestures and key events on UI
              elements

              Options:
                    --device=PARAM  Device serial number or emulator ID (as reported
                                    by 'adb devices')
              Commands:
                key     Press a hardware button, navigation key, or Android keycode
                scroll  Scroll a container element, optionally until a target
                        element appears
                swipe   Swipe from a UI element matching a selector in a given
                        direction
                tap     Tap on a UI element matching a selector
                text    Type text into a UI element matching a selector

    install
              Usage: android install [-h] [--apks=PARAM] [--build-system=PARAM] [--build-working-dir=PARAM]
                                     [--build-workspace=PARAM] [--device=PARAM] [--install-options=PARAM]
                                     [--use-delta-install] [<apks_or_reference>] [--
                                     <build_args>]
              Installs an Android app (one or more APKs) on a connected device or
              emulator without activating any components, using incremental
              optimizations for faster deployment than `adb`

              Options:
                    --apks=PARAM               The paths to the APKs, comma
                                               separated
                    --build-system=PARAM       Build system name, for example
                                               gradle, bazel, or a custom build
                                               system from .androidconfig (by
                                               default, detected from the workspace)
                    --build-working-dir=PARAM  Directory to resolve the build from
                                               (the default value is the current
                                               directory)
                    --build-workspace=PARAM    Workspace root directory (by default,
                                               detected from the working directory)
                    --device=PARAM             The device serial number
                    --install-options=PARAM    Additional options or flags to pass
                                               to package manager install (for
                                               example, `-g`, `-d`)
                    --use-delta-install        Use fast delta install (speeds up
                                               incremental updates by transferring
                                               only modified code and resources;
                                               default: `true`)

              Positional Parameters:
                <apks_or_reference>  APK file path(s) or a build reference
                                     ([system://][path]?[target])
                -- <build_args>      Arguments passed verbatim to the build system.
                                     Use -- to separate from other arguments

    layout
              Usage: android layout [-dhp] [--device=PARAM] [--flat] [--full] [--no-idle]
                                    [--output=PARAM]
              Returns the layout tree of an app

              Options:
                    --device=PARAM  The device serial number
                -d, --diff          Deprecated; no-op flag. Will be removed in a
                                    future release
                    --flat          Returns a flat list instead of a tree
                    --full          Returns the full tree, including non-interactive
                                    and hidden elements
                    --no-idle       Don't wait for layout idle state when fetching
                                    layout
                -o, --output=PARAM  Writes the layout to the specified file or
                                    directory. If omitted, prints to standard output
                -p, --pretty        Pretty-prints the returned JSON

    preview
              Usage: android preview [-h] [COMMAND]
              Renders Jetpack Compose @Preview functions to PNG images and
              optionally exports component tree JSON files. Runs without a device or
              an IDE
              Commands:
                list     Lists available Jetpack Compose @Preview functions in a
                         target
                release  Frees the resources currently held by the preview rendering
                         engine
                render   Builds a target and renders its Jetpack Compose @Preview
                         functions to PNG images and optional component tree JSON
                         files

    profiler
              Usage: android profiler [-h] [COMMAND]
              Profiles Android apps, games, and devices
              Commands:
                heapdump     Capture Android JVM heap dump snapshots (requires API
                             31+ for --type=perfetto, or API 29+ with --type=hprof)
                leakcanary   Detect memory leaks with LeakCanary (requires API 29+)
                session      Manage profiling sessions of any type: list them, query
                             their status, or terminate them
                systemtrace  System tracing tools. Captures CPU scheduling, thread
                             slices, frame lifecycle, GPU counters, memory usage,
                             Vulkan timing, and Jetpack Compose composition into a
                             Perfetto trace file

    run
              Usage: android run [-h] [--activity=PARAM] [--apks=PARAM] [--build-system=PARAM]
                                 [--build-working-dir=PARAM] [--build-workspace=PARAM]
                                 [--debug] [--device=PARAM] [--install-options=PARAM]
                                 [--type=PARAM] [--use-delta-install]
                                 [<apks_or_reference>] [-- <build_args>]
              Deploys and launches an Android app on a connected device or emulator

              Options:
                    --activity=PARAM           The activity name
                    --apks=PARAM               The paths to the APKs, comma
                                               separated
                    --build-system=PARAM       Build system name, for example
                                               gradle, bazel, or a custom build
                                               system from .androidconfig (by
                                               default, detected from the workspace)
                    --build-working-dir=PARAM  Directory to resolve the build from
                                               (the default value is the current
                                               directory)
                    --build-workspace=PARAM    Workspace root directory (by default,
                                               detected from the working directory)
                    --debug                    Run in debug mode
                    --device=PARAM             The device serial number
                    --install-options=PARAM    Additional options or flags to pass
                                               to package manager install (for
                                               example, `-g`, `-d`)
                    --type=PARAM               The component type (`ACTIVITY`,
                                               `WATCH_FACE`, `TILE`, `COMPLICATION`,
                                               `DECLARATIVE_WATCH_FACE`,
                                               `WEAR_WIDGET`)
                    --use-delta-install        Use fast delta install (speeds up
                                               incremental updates by transferring
                                               only modified code and resources;
                                               default: `true`)

              Positional Parameters:
                <apks_or_reference>  APK file path(s) or a build reference
                                     ([system://][path]?[target])
                -- <build_args>      Arguments passed verbatim to the build system.
                                     Use -- to separate from other arguments

    screen
              Usage: android screen [-h] [COMMAND]
              Captures and inspects the screen of a connected Android device or
              emulator
              Commands:
                capture  Outputs the device screen to a PNG
                resolve  Targets UI elements visually. Substitutes bounding box
                         coordinates from an annotated screenshot into a string,
                         replacing all instances of `#N` with the center coordinates
                         of the bounding box labeled `N`

    sdk
              Usage: android sdk [-h] [--ignore-outdated-xmls] [--platform=PARAM]
                                 [COMMAND]
              Manages the Android SDK installation. Includes commands to install,
              update, remove, and list available and installed SDK packages

              Options:
                    --ignore-outdated-xmls  When installing or updating packages, do
                                            not update other packages' XML files
                    --platform=PARAM        Target platform `<os>_<arch>` (for
                                            example, `linux_x86_64`, `mac_arm64`, or
                                            `windows_x86`); defaults to the current
                                            host
              Commands:
                install  Installs SDK packages
                list     Lists installed and available SDK packages
                remove   Removes packages from the SDK
                update   Updates one or all packages to the latest version

    signals
              Usage: android signals [-h] [COMMAND]
              Queries app stability and field telemetry from Crashlytics
              Commands:
                context  Lists accessible Crashlytics projects and apps
                crashes  Lists, describes, and analyzes field-reported crash, ANR,
                         and non-fatal issues
                heaps    Lists, describes, and downloads heap dumps collected on
                         low-memory events

    skills
              Usage: android skills [-h] [COMMAND]
              Manages Android CLI skills. Includes commands to install, remove,
              list, and search for skills by keyword
              Commands:
                add     Installs a specific skill by its ID to your environment
                find    Searches for available skills in the repository matching a
                        keyword
                list    Lists installed and available skills
                remove  Removes an installed skill by its ID
                update  Updates installed skills

    studio
              Usage: android studio [-h] [COMMAND]
              Connects Android CLI to a running Android Studio instance to analyze
              files, find declarations and usages, and look up library versions
              Commands:
                analyze-file      Analyzes a file in Android Studio
                check             Checks the status of running Android Studio
                                  instances
                find-declaration  Finds the declaration of a symbol
                find-usages       Finds usages of a symbol
                open-file         Opens a file in Android Studio
                version-lookup    Looks up the latest available versions of Maven
                                  artifacts, Android versions, and SDK tools

    update
              Usage: android update [-h] [--url=PARAM]
              Updates Android CLI to the latest version

              Options:
                    --url=PARAM  The URL to download the update from
<!-- END_FILE path=android/skills/devtools/android-cli/SKILL.md -->

<!-- BEGIN_FILE path=android/skills/jetpack-compose/adaptive/SKILL.md -->

## File: `android/skills/jetpack-compose/adaptive/SKILL.md`

Source: https://raw.githubusercontent.com/android/skills/main/jetpack-compose/adaptive/SKILL.md

---
name: adaptive
description: Instructions to make or update an app's UI so that it adapts to different
  Android devices including phones, tablets, foldables, laptops, desktop, TV, Auto,
  and XR. It includes fixing letterboxing (removing black lines or bars when an app
  is letterboxed in compatibility mode), handling different window sizes, pointing
  devices (such as mouse) and text entry devices (such as keyboard) using the Compose
  MediaQuery API, and preserving UI, navigation, scroll, and media playback state
  across configuration changes (such as folding/unfolding a foldable, rotating a device,
  or resizing a window). It also covers multi-pane layouts using Navigation3 Scenes,
  adaptive UI components (such as buttons) with varying target sizes, and adaptive
  layouts (including navigation areas - nav rails and nav bars) using the Compose
  Grid and FlexBox APIs. It also covers desktop experiences with keyboard shortcuts,
  tooltips and custom cursors.
license: Complete terms in LICENSE.txt
metadata:
  author: Google LLC
  last-updated: '2026-12-05'
  keywords:
  - android
  - ui
  - adaptive
  - Grid
  - FlexBox
  - MediaQuery
  - navigation
  - foldables
  - state
  - resizability
  - configuration-changes
  - keyboard shortcuts
  - tooltips
  - custom cursors
  - letterboxing
  - letterbox
---

## Prerequisites

The app must:

- Use Compose for all screens. If it's still using Fragments or Views, suggest using the XML to Compose skill to migrate those screens.
- Use Jetpack Navigation 3. If it doesn't, suggest the Navigation 3 skill to migrate the app.

## Workflow to make an app adaptive

To make an app adaptive, follow these steps or a subset of them adapting to the
task.

- Step 1: Verify current UI
- Step 2: Fix letterboxing (black lines or bars)
- Step 3: Make the navigation bar adaptive
- Step 4: Add multi-pane layouts
- Step 5: Make vertical lists adaptive by changing the number of columns
- Step 6: Hide app bars when scrolling
- Step 7: Preserve UI state across configuration changes
- Step 8: Add desktop experiences
- Step 9: Support foldable devices

## Step 1. Verify current UI

Ensure that screenshot tests exist to verify the current UI on different form
factors. If they don't exist, add the [Compose Preview Screenshot Testing
tool](references/android/studio/preview/compose-screenshot-testing-with-testsuites.md). Use the following annotation to create previews for all the major form
factors. For example:


```kotlin
@Preview(name = "Phone", device = Devices.PHONE, showBackground = true)
@Preview(name = "Foldable", device = Devices.FOLDABLE, showBackground = true)
@Preview(name = "Tablet", device = Devices.TABLET, showBackground = true)
@Preview(name = "Desktop", device = Devices.DESKTOP, showBackground = true)
annotation class FormFactorPreviews

@PreviewTest
@FormFactorPreviews
@Composable
fun FeedScreenPreview() {
    SnippetsTheme {
        Box {
            Text("My Screen")
        }
    }
}
```

<br />

## Step 2: Fix letterboxing (black lines or bars)

When the app or a screen is letterboxed (has black lines or bars around it), or
when asked to remove letterboxing, you must read the
[Letterboxing reference](references/letterboxing.md) and follow its instructions.

## Step 3. Make the navigation bar adaptive

Bottom navigation bars are optimized for touch input when the user is holding a
phone in portrait mode. On larger screen hand-held devices, like tablets and
unfolded foldables, the navigation area must be accessible from the edge of the
screen (navigation rail).

If you need to provide more screen space for the content, hide the
navigation area. Examples of this include:

- Hiding the navigation bar when the user scrolls down and showing it again when the user scrolls up. The assumption is that when the user is scrolling down, they are consuming content but when scrolling up they are trying to navigate away from that content.
- Hiding the navigation area when its content is distracting. For example, in camera previews or when displaying a full-screen photo.

When the detail screen is displayed full-screen on mobile, full-screen mode must
be deactivated on larger screens.

Steps to migrate:

- Locate the existing navigation bar.
- Convert each item to a `NavigationSuiteItem`.
- Identify whether the navigation bar's visibility changes. For example, if it is wrapped with an `AnimatedContent` or `AnimatedVisibility` composable. If so, follow the guidance in the "Control navigation area visibility".
- Replace the container that held the navigation bar (often a `Scaffold`) with `NavigationSuiteScaffold` from the Material 3 adaptive layouts library.
- Supply the navigation items using the `navigationItems` parameter of `NavigationSuiteScaffold`.

### Step 3.1. Control navigation area visibility

If the navigation bar's visibility changes - it is hidden under certain
scenarios or on certain screens - this behavior must be maintained with the
adaptive navigation area. This is done using `NavigationSuiteScaffold`'s `state`
parameter.

Steps to migrate:

- Identify the scenarios under which the navigation bar is hidden. This is usually done with a boolean variable for the visibility. Use `isNavBarVisible` or `shouldShowNavBar` as the variable name.
- Create an instance of `NavigationSuiteScaffoldState` using `rememberNavigationSuiteScaffoldState()` and pass it to `NavigationSuiteScaffold`.
- When the navigation area visibility changes, use a `LaunchedEffect` to call `show` or `hide` on the `NavigationSuiteScaffoldState`.

For example:


```kotlin
// Pass this variable to any composable that needs to control the navigation area visibility
var isNavBarVisible by remember { mutableStateOf(true) }
val scaffoldVisibilityState = rememberNavigationSuiteScaffoldState()

NavigationSuiteScaffold(
    navigationSuiteItems = navItems,
    state = scaffoldVisibilityState
) {
    // Main content
}

LaunchedEffect(isNavBarVisible){
    if (isNavBarVisible) {
        scaffoldVisibilityState.show()
    } else {
        scaffoldVisibilityState.hide()
    }
}
```

<br />

## Step 4. Add multi-pane layouts using Navigation 3 Scenes

Analyze the codebase looking for related screens - tapping on something in one
screen opens another screen that shows information related to the first. There
are two canonical screen relationships: list-detail and supporting pane.

IMPORTANT: You must use the Navigation 3 `SceneStrategy` approach to implement
multi-pane layouts. Do not use `ListDetailPaneScaffold` or
`SupportingPaneScaffold`.

### Step 4.1. List-detail

#### Identify the list and detail screens

List-detail layouts display a list of items (this is the list screen) and
clicking on an item opens a new screen that shows more details about that item
(the detail screen).

Typical usage includes productivity apps like email, notes, and messaging.

Unless requested explicitly, avoid this pattern when the detail content requires
substantial screen space (e.g., images or media that benefits from a full-screen
presentation).

#### Add a Material list-detail SceneStrategy

- Add the `androidx.compose.material3.adaptive:adaptive-navigation3` library
- Create an `androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy` using `rememberListDetailSceneStrategy`
- Pass the `ListDetailSceneStrategy` to `NavDisplay` using its `sceneStrategies` parameter

#### Use metadata to identify the list and detail screens

- Add metadata using `entry(metadata = ...)` or `NavEntry(metadata = ...)` to the list entry using `ListDetailSceneStrategy.listPane(detailPlaceholder = {
  <placeholder composable> })`.
- Use the `detailPlaceholder` parameter to add a placeholder on the detail screen when no list items are selected.
- Add metadata to the detail entry using `ListDetailSceneStrategy.detailPane()`.

#### Important considerations

- When a detail screen displays its content full-screen on mobile (content fills the entire screen, bars or rails are hidden), full-screen mode must be deactivated if it's part of a list-detail layout.
- Detail screens must not show a back arrow when on a list-detail layout.

For a reference implementation, check the [Nav3 **Material** List Detail
recipe](references/android/guide/navigation/navigation-3/recipes/material-listdetail.md).

### Step 4.2. Supporting pane

Identify supporting pane screens where a main screen displays a single item, and
selecting it opens a "supporting screen" with more details. The supporting
screen complements the main screen and is shown in a supporting pane.

#### Add a Material supporting pane `SceneStrategy`

- If you haven't already, add the `androidx.compose.material3.adaptive:adaptive-navigation3` library
- Create an `androidx.compose.material3.adaptive.navigation3.SupportingPaneSceneStrategy` using `rememberSupportingPaneSceneStrategy`
- Pass the `SupportingPaneSceneStrategy` to `NavDisplay` using its `sceneStrategies` parameter

#### Use metadata to identify the main and supporting screens

- Add metadata using `entry(metadata = ...)` or `NavEntry(metadata = ...)` to the main entry using `SupportingPaneSceneStrategy.mainPane()`
- Add metadata to the supporting entry using `SupportingPaneSceneStrategy.supportingPane()`

### Step 4.3. Run screenshot tests

If you have made changes, record new reference files. Ask the user to visually
verify that the new layouts are correct.

## Step 5. Make vertical lists adaptive by changing the number of columns

### Step 5.1. Make lazy lists adaptive

Look for the following vertical list composables: `LazyColumn`,
`LazyVerticalGrid`, `LazyVerticalStaggeredGrid`.

Steps to migrate:

- Choose a suitable minimum width in dp for the column. The item must be clearly visible to the user at this width.
- For `LazyColumn`: change to a `LazyVerticalGrid` and follow the instruction later
- For `LazyVerticalGrid`: change the `columns` parameter to use `GridCells.Adaptive(<width>.dp)`
- For `LazyVerticalStaggeredGrid`: change the `columns` parameter to use `StaggeredGridCells.Adaptive(<width>.dp)`

### Step 5.2. Migrate non-lazy lists to Grid

WARNING: Grid is an experimental API available from Compose 1.11.0-beta01.
Confirm with the user that they are happy to use an experimental API in their
codebase.

Look for any `Column` that contains multiple items of the same type and replace
it with `Grid`. Do not replace it with `LazyVerticalGrid` or any other lazy
layout. Do not place `Grid` inside the existing `Column`. Completely replace it.

`Grid` is configured by supplying a lambda (an extension function on
`GridConfigurationScope`) to its `config` parameter. Inside the lambda,
`constraints` provides the minimum and maximum dimensions of the grid container
and can be used to change the number of rows and columns based on the available
size. For example, the following code configures `Grid` such that when the
available width is:

- less than 800dp, a 2x4 grid is used
- 800dp or more, a 4x2 grid is used


```kotlin
Grid(
    config = {
        val maxWidthDp = constraints.maxWidth.toDp()
        val (cols, rows) = if (maxWidthDp < 800.dp){
            2 to 4
        } else{
            4 to 2
        }

        val gapSizeDp = 8.dp
        val cellSize = ((maxWidthDp - (gapSizeDp * (cols - 1))) / cols).coerceAtLeast(0.dp)
        repeat(cols) { column(cellSize) }
        repeat(rows) { row(cellSize) }
        gap(gapSizeDp)
    }
) { /** items **/ }
```

<br />

`Grid` is an experimental API so add the `@OptIn(ExperimentalGridApi::class)`
annotation to any function that uses it.

## Step 6: Hide App Bars when scrolling

In an app with multiple top-level destinations, each screen must manage its own
app bar state independently. There are two main scroll behaviors:

- `exitUntilCollapsedScrollBehavior`: Hides on scroll down, stays hidden while you scroll up until you reach the very top (0 offset).
- `enterAlwaysScrollBehavior`: Hides on scroll down, shows immediately on scroll up.

## Step 7: Preserve UI state across configuration changes

IMPORTANT: **Never** add `android:configChanges` or `android:screenOrientation`
to `AndroidManifest.xml` to suppress Activity recreation or lock orientation.
Opting out of recreation hides state-loss bugs instead of fixing them, breaks
adaptive resource reloading, and prevents an app's process from restarting.

When fixing state loss across configuration changes, systematically audit
**every** usage of `remember` across all screens, components, and state holders
(in other words, do not only search for `remember { mutableStateOf(...) }`):

### Step 7.1. Preserve primitive and custom UI state in Composables

- Replace `remember { mutableStateOf(...) }` with `rememberSaveable { mutableStateOf(...) }` for user input and interactive UI state, such as `TextField` draft text, search queries, scroll position, and toggle states.
- Key state on relevant identifiers when appropriate (e.g., `rememberSaveable(conversationId) { mutableStateOf("") }`).
- For custom data classes or collections (for example, a `Set`) that are not natively `Bundle`-saveable:
  - When delegating a `MutableState<T>` via `var state by rememberSaveable(...) { mutableStateOf(...) }`, pass your custom `Saver` using **`stateSaver`** (do **not** pass `saver = ...` when the block returns `MutableState<T>`):


```kotlin
// this Saver implementation converts CustomState object which we don't know how to save
// to List<String> which we can save
private val CustomStateSaver = Saver<CustomState, List<String>>(
    save = { customState -> customState.values.map { it.value } },
    restore = { values -> CustomState(values.map { CustomStateValue.valueOf(it) }.toSet()) }
)

@Composable
fun MyComposable() {
    var customState by rememberSaveable(stateSaver = CustomStateSaver) {
        mutableStateOf(CustomState())
    }
}
```

<br />

- Alternatively, annotate the class with `@Serializable` and use `rememberSerializable`.

### Step 7.2. Preserve scroll state in lazy and scrollable layouts

Plain `remember { LazyListState() }`, `remember { LazyGridState() }`, and
`remember { ScrollState(...) }` do **not** save scroll position across
configuration changes because they bypass the state class's `Saver`.

Inspect all scrollable containers (`LazyColumn`, `LazyRow`, `LazyVerticalGrid`,
`LazyHorizontalGrid`, `LazyVerticalStaggeredGrid`, `Modifier.verticalScroll`,
and `Modifier.horizontalScroll`) across all screens and reusable components, and
replace plain `remember` instantiations with the built-in saveable factory
functions:

- `remember { LazyListState() }` -\> `rememberLazyListState()`
- `remember { LazyGridState() }` -\> `rememberLazyGridState()`
- `remember { LazyStaggeredGridState() }` -\> `rememberLazyStaggeredGridState()`
- `remember { ScrollState(initial = 0) }` -\> `rememberScrollState()`

### Step 7.3. Preserve Navigation 3 state and multiple back stacks

Check out the Navigation 3 guide to [Save and manage navigation state](references/android/guide/navigation/navigation-3/save-state.md)
for details.

### Step 7.4. Preserve media playback state (`ExoPlayer` / Media3)

When an MediaPlayer (such as `ExoPlayer`) is created inside a composable with `remember`, it is
released on disposal and recreated from scratch on configuration change,
resetting playback to `0:00` and auto-playing even if the user had paused the
video.

To preserve `ExoPlayer` playback state (`currentPosition` and `playWhenReady`):

1. Store `savedPositionMs` (`mutableLongStateOf(0L)`) and `savedPlayWhenReady` (`mutableStateOf(true)`) using `rememberSaveable(videoResId)`.
2. **Keep saved state updated during playback --- do not only save in `onDispose`** : update `savedPlayWhenReady` and `savedPositionMs` in a `Player.Listener` (`onPlayWhenReadyChanged`, `onPositionDiscontinuity`) **and** periodically inside a `LaunchedEffect(player)` loop while active.
3. **Initialize the player with the restored state** : Set `playWhenReady = savedPlayWhenReady` and call `seekTo(savedPositionMs)` before `prepare()`.
4. **Guard `LifecycleStartEffect` so it does not auto-play a paused video or overwrite `savedPlayWhenReady`** :
   - In `LifecycleStartEffect(player)`, only call `player.play()` when `savedPlayWhenReady` is `true` (otherwise a paused video will start playing again after restoration).
   - In `onStopOrDispose`, capture `val wasPlaying = player.playWhenReady` and `savedPositionMs = player.currentPosition` before calling `player.pause()`, then restore `savedPlayWhenReady = wasPlaying` so that `player.pause()` on stop/dispose does not overwrite `savedPlayWhenReady` to `false`:


```kotlin
@UnstableApi
@Composable
private fun rememberExoPlayer(@RawRes videoResId: Int, fromUri: Unit.(Uri) -> MediaItem): ExoPlayer {
    val context = LocalContext.current
    var savedPositionMs by rememberSaveable(videoResId) { mutableLongStateOf(0L) }
    var savedPlayWhenReady by rememberSaveable(videoResId) { mutableStateOf(true) }

    val player = remember(videoResId) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(RawResourceDataSource.buildRawResourceUri(videoResId)))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = savedPlayWhenReady
            seekTo(savedPositionMs)
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                savedPlayWhenReady = playWhenReady
                savedPositionMs = player.currentPosition
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                savedPositionMs = newPosition.positionMs
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (isActive) {
            savedPositionMs = player.currentPosition
            delay(200)
        }
    }

    LifecycleStartEffect(player) {
        if (savedPlayWhenReady) {
            player.play()
        }
        onStopOrDispose {
            val wasPlaying = player.playWhenReady
            savedPositionMs = player.currentPosition
            player.pause()
            savedPlayWhenReady = wasPlaying
        }
    }

    return player
}
```

<br />

## Step 8: Add desktop experiences

### Step 8.1: Identify the required desktop feature

Look at the user's prompt, requirements, or uploaded files to determine which
desktop feature needs to be implemented.

### Step 8.2: Run feature-specific processing

Based on the feature identified, you must read the corresponding reference file
and follow its instructions:

- **Keyboard Shortcuts** -\> read [`references/keyboard_shortcuts.md`](references/keyboard_shortcuts.md)
- **Tooltips** -\> read [`references/tooltips.md`](references/tooltips.md)
- **Custom Cursors** -\> read [`references/custom_cursors.md`](references/custom_cursors.md)

Each reference starts by searching the whole app for the targets of that
feature. Write that list down first, implement all of it (not only the first
screen you open), and re-check the list before you finish.

## Step 9. Support foldable devices

Tabletop mode allows users to view and interact with content while their
foldable device is placed on a flat surface. The top screen is angled at a
convenient viewing angle and provides visual content. The bottom screen is flat
on the surface and provides controls for that content.

To support foldable devices, identify any screens that provide the following:

- Media and audio playback or streaming: The video or audio content renders on the upright top display. Comments, details, and playback scrubber controls render on the flat bottom surface.
- Video calls: Remote participants display on the upright screen. Microphone and camera toggles, participant lists, and chat controls sit on the flat bottom surface.
- Camera capture: The camera viewfinder displays on the upright screen. The shutter button, zoom controls, and exposure sliders sit on the flat bottom surface for hands-free photography.
- Photo editing: The image canvas displays unobstructed on the upright screen. Sliders, preset palettes, and curves remain accessible on the flat bottom surface.
- Audio mixing: Waveforms and stem controls display on the upright screen. Turntable decks and pads sit on the flat bottom surface.
- Cooking: Viewing recipe instructions hands-free on the upright screen while keeping timers or step navigation on the bottom screen.
- Slide shows: Viewing presentation slides on the top screen with presenter notes or navigation on the bottom screen.

To create layouts for foldables on these screens, you must read
[tabletop posture](references/foldable-tabletop.md).

## Final step: Build and test

Build the app and run the local tests. If the project has screenshot tests, run
them but DO NOT update the reference images. Prompt the user to do this after
they have viewed the screenshot diffs.

## Additional documentation for experimental adaptive APIs

The following APIs are available from Compose 1.11.0.

### FlexBox

Check the FlexBox documentation:

- [Overview](references/android/develop/ui/compose/layouts/adaptive/flexbox/index.md)
- [Get started - setup](references/android/develop/ui/compose/layouts/adaptive/flexbox/get-started.md)
- [Set container behavior](references/android/develop/ui/compose/layouts/adaptive/flexbox/container-behavior.md)
- [Set item behavior](references/android/develop/ui/compose/layouts/adaptive/flexbox/item-behavior.md)

## MediaQuery

Check the [MediaQuery documentation](references/android/develop/ui/compose/layouts/adaptive/mediaquery/index.md) when you need to query the device's
screen size, pointer precision, keyboard type, whether it has cameras or
microphones, and other device capabilities.

## Grid

Check the Grid documentation when you need to display a fixed number of items in
a grid layout:

- [Overview](references/android/develop/ui/compose/layouts/adaptive/grid/index.md)
- [Get started - setup](references/android/develop/ui/compose/layouts/adaptive/grid/get-started.md)
- [Set container properties](references/android/develop/ui/compose/layouts/adaptive/grid/container-properties.md)
- [Set item properties](references/android/develop/ui/compose/layouts/adaptive/grid/item-properties.md)
<!-- END_FILE path=android/skills/jetpack-compose/adaptive/SKILL.md -->

<!-- BEGIN_FILE path=android/skills/performance/r8-analyzer/SKILL.md -->

## File: `android/skills/performance/r8-analyzer/SKILL.md`

Source: https://raw.githubusercontent.com/android/skills/main/performance/r8-analyzer/SKILL.md

---
name: r8-analyzer
description: Analyzes Android build files and R8 keep rules to identify redundancies,
  broad package-wide rules, and rules that subsume library consumer keep rules. Use
  this skill when developers want to optimize their Android app's size, remove redundant
  or overly broad keep rules, or troubleshoot ProGuard configurations. Don't use for
  general Gradle build errors, Compose UI performance, or runtime CPU profiling.
license: Complete terms in LICENSE.txt
metadata:
  author: Google LLC
  last-updated: '2026-12-10'
  keywords:
  - R8
  - proguard
  - keep rules
  - app size
  - optimization
  - shrinking
  - minification
  - obfuscation
---

## Step 1. Setup and configuration check

- Inspect `build.gradle`, `build.gradle.kts`, and `gradle.properties`.
- Use [references/CONFIGURATION.md](references/CONFIGURATION.md) to identify missing optimizations.
- **AGP** : If the version is lower than 9.3, suggest migration to 9.3 for the simplified [`optimization {}` DSL](references/android/topic/performance/app-optimization/enable-app-optimization.md) and the Configuration Analyzer task.
- **Full mode** : Verify `android.enableR8.fullMode=false` is removed from the `gradle.properties` file.

## Step 2. Analysis path selection

- Inspect `build.gradle`, `build.gradle.kts`, `settings.gradle`, `settings.gradle.kts`, `gradle.properties`, and `libs.versions.toml` to get the AGP and R8 versions. An R8 version pinned in `settings.gradle(.kts)` replaces the R8 bundled with AGP.
- Find the app module (usually `app`) and a build variant with R8 enabled (usually `release`). The following commands use them as `<module>` and `<Variant>`, for example `:app:minifyReleaseWithR8`.
- The helper scripts are in this skill's `scripts/` directory. In the following
  commands, `<skill_dir>` is this skill's directory. Run every command from the
  project root.

- **If AGP \>= 9.3.0** : Proceed to **Path A (Standalone Task)**.

- **If AGP \< 9.3.0** : Proceed to **Path B (Quantitative)**.

### Path A: Standalone Gradle task (AGP \>= 9.3.0)

- **Step 1: Check requirements** : Python and the `protobuf` package 6.33.4 or later are mandatory (used by [`scripts/keep_radius_pb2.py`](scripts/keep_radius_pb2.py)). Install it with `pip install "protobuf>=6.33.4"`; versions lower than 6.33.4 fail on import with a `VersionError` or `ImportError`.
- **Step 2: Run standalone task on R8-enabled build** : For the module and variant you found during path selection, run `./gradlew :<module>:analyze<Variant>R8Config` (for example, `./gradlew :app:analyzeReleaseR8Config`). It generates the report in `<module>/build/reports/r8/` (for example, `app/build/reports/r8/r8-config-analyzer-release.pb`). You must wait for this command to finish before proceeding.
- **Step 3: Convert to JSON** : You must explicitly run the conversion script [`scripts/convert_pb_to_json.py`](scripts/convert_pb_to_json.py) as `python3 <skill_dir>/scripts/convert_pb_to_json.py` with arguments `<module>/build/reports/r8` and `tmp/keepradius/keepruleradius.json`. Wait for this command to finish.
- **Step 4: Analyze** : You must explicitly run the analysis script [`scripts/analyze.py`](scripts/analyze.py) by executing `python3 <skill_dir>/scripts/analyze.py tmp/keepradius/keepruleradius.json`. This outputs `tmp/keepradius/analysis_result.txt`. Wait for this command to finish.

### Path B: Invoke R8 release build (AGP \< 9.3.0)

- **Step 1: Check requirements** : Python and the `protobuf` package 6.33.4 or later are mandatory: `pip install "protobuf>=6.33.4"`.
- **Step 2: Generate and analyze** : You must run the shell commands described in [references/FULL_BUILD_CONFIG_ANALYZER.md](references/FULL_BUILD_CONFIG_ANALYZER.md) to temporarily update the R8 version in `settings.gradle(.kts)` to 9.4.34 or later (so R8 generates the report), generate the proto report in `tmp/r8analysis/`, convert it to `tmp/r8analysis/keepruleradius.json`, analyze the result, and revert the temporary `settings.gradle(.kts)` change.
- **Step 3: Analyze** : Verify that the analysis outputs `tmp/r8analysis/analysis_result.txt` for scores and rule impact metrics.

## Step 3. Report generation

- **Format** : Follow [references/REPORT_FORMAT.md](references/REPORT_FORMAT.md) strictly.
- **Redundant rules** : Check keep rules against [references/INSPECT-RULES.md](references/INSPECT-RULES.md). If a keep rule matches a pattern in [references/INSPECT-RULES.md](references/INSPECT-RULES.md), include the guidance and remediation from that reference alongside the impact metrics.
- **Input** : Extract metrics (Scores, Impacts, Example Classes, rule origins) directly from the generated file `tmp/keepradius/analysis_result.txt` if using Path A, or `tmp/r8analysis/analysis_result.txt` if using Path B.
- **Output** : Short progress updates are fine while Gradle runs; the final message is the report only. Output only the raw Markdown report in the chat. Do not output conversational filler (for example, "Here is your report..."). Do not provide recommendations, next steps, or any other text outside of the sections defined in [references/REPORT_FORMAT.md](references/REPORT_FORMAT.md). Do not mention the path used for analysis of the configuration.

## Constraints

- **Strict output limit**: The final output must strictly be the Markdown report and nothing else.
- **No code changes** : Research and suggest only; do not modify project files. Create files only under `tmp/` (analysis output, the settings backup, and any scratch scripts), and never write the report to a file. The one exception is the temporary R8 `classpath` in `settings.gradle(.kts)` that Path B needs when the project doesn't already pin R8 9.4.34 or later: ask the user first when running interactively, and revert it after the analysis (see [references/FULL_BUILD_CONFIG_ANALYZER.md](references/FULL_BUILD_CONFIG_ANALYZER.md)). If that change is needed but the user says no, or asks you not to edit build files, report rule-level and build file findings without scores and say why.
- **No placeholder scores** : Never print `N/A%` as a score.
- **No redundancy**: Do not explain R8 benefits or reference skill internal files in the report.
- **Focus**: Omit sections (for example, Subsumed Rules, Configuration) if no issues or items are found.
<!-- END_FILE path=android/skills/performance/r8-analyzer/SKILL.md -->

<!-- BEGIN_FILE path=android/skills/system/edge-to-edge/SKILL.md -->

## File: `android/skills/system/edge-to-edge/SKILL.md`

Source: https://raw.githubusercontent.com/android/skills/main/system/edge-to-edge/SKILL.md

---
name: edge-to-edge
description: Use this skill to migrate your Jetpack Compose app to add adaptive edge-to-edge
  support and troubleshoot common issues. Use this skill to fix UI components (like
  buttons or lists) that are obscured by or overlapping with the navigation bar or
  status bar, fix IME insets, and fix system bar legibility.
license: Complete terms in LICENSE.txt
metadata:
  author: Google LLC
  last-updated: '2026-08-24'
  keywords:
  - android
  - compose
  - system bars
  - edge-to-edge
  - status bar
  - navigation bar
---

## Prerequisites

- Project **MUST** use Android Jetpack Compose.
- Project **MUST** target SDK 35 or later. If the SDK is lower than 35, increase the SDK to 35.

## Step 1: plan

1. Locate and analyze all Activity classes to detect which have existing edge-to-edge support. For every Activity without edge-to-edge, plan to make each Activity edge-to-edge.
2. In each Activity, Locate and analyze all lists and FAB components to detect which have existing edge-to-edge support. For every component without edge-to-edge support, plan to make each of these components edge-to-edge.
3. In each Activity, scan for `TextField`, `OutlinedTextField`, or `BasicTextField`. If found, then you **MUST** verify the IME doesn't hide the input field by following the IME section of this skill.

## Step 2: add edge-to-edge support

1. Add `enableEdgeToEdge` before `setContent` in `onCreate` in each Activity that does not already call `enableEdgeToEdge`.
2. Add `android:windowSoftInputMode="adjustResize"` in the AndroidManifest.xml for all Activities that use a soft keyboard.

## Step 3: apply insets

- The app **MUST** apply system insets, or align content to rulers, so critical
  UI remains tappable. Choose only one method to avoid double padding:

  1. **PREFERRED:** When available, use `Scaffold`s and pass `PaddingValues` to the content lambda.


  ```kotlin
  Scaffold { innerPadding ->
      // innerPadding accounts for system bars and any Scaffold components
      LazyColumn(
          modifier = Modifier
              .fillMaxSize()
              .consumeWindowInsets(innerPadding),
          contentPadding = innerPadding
      ) { /* Content */ }
  }
  ```

  <br />

  1. **PREFERRED:** When available, use the automatic inset handling or padding modifiers in material components.

     - Material 3 Components manages safe areas for its own components, including:
       - `TopAppBar`
       - `SmallTopAppBar`
       - `CenterAlignedTopAppBar`
       - `MediumTopAppBar`
       - `LargeTopAppBar`
       - `BottomAppBar`
       - `ModalDrawerSheet`
       - `DismissibleDrawerSheet`
       - `PermanentDrawerSheet`
       - `ModalBottomSheet`
       - `NavigationBar`
       - `NavigationRail`
     - For Material 2 Components, use the `windowInsets`parameter to apply insets manually for `BottomAppBar`, `TopAppBar` and `BottomNavigation`. **DO NOT** apply padding to the parent container; instead, pass insets directly to the App Bar component. Applying padding to the parent container prevents the App Bar background from drawing into the system bar area. For example, for `TopAppBar`, choose only one of the following options:
       1. **PREFERRED:** `TopAppBar(windowInsets = AppBarDefaults.topAppBarWindowInsets)`
       2. `TopAppBar(windowInsets = WindowInsets.systemBars.exclude(WindowInsets.navigationBars))`
       3. `TopAppBar(windowInsets = WindowInsets.systemBars.add(WindowInsets.captionBar))`
  2. For components outside a Scaffold, use padding modifiers, such as `Modifier.safeDrawingPadding()` or `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)`.


     ```kotlin
     Box(
         modifier = Modifier
             .fillMaxSize()
             .safeDrawingPadding()
     ) {
         Button(
             onClick = {},
             modifier = Modifier.align(Alignment.BottomCenter)
         ) {
             Text("Login")
         }
     }
     ```

     <br />

  3. For deeply nested components with excessive padding, use `WindowInsetsRulers` (e.g. `Modifier.fitInside(WindowInsetsRulers.SafeDrawing.current)`). See the *IME* section for a code sample.

  4. When you need an element (e.g. a custom header or decorative scrim) to
     equal the dimensions of a system bar, use inset size modifiers (e.g.
     `Modifier.windowInsetsTopHeight(WindowInsets.systemBars)`).
     See the *Lists* section for a code sample.

## Adaptive Scaffolds

- `NavigationSuiteScaffold` manages safe areas for its own components, like the `NavigationRail` or `NavigationBar`. However, the adaptive scaffolds (e.g. `NavigationSuiteScaffold`, `ListDetailPaneScaffold`) don't propagate PaddingValues to their inner contents. You **MUST** apply insets to **individual** screens or components (e.g., list `contentPadding` or FAB padding) as described in *Step 3* . **DO NOT** apply `safeDrawingPadding` or similar modifiers to the `NavigationSuiteScaffold` parent. This clips and prevents an edge-to-edge screen.

## IME

- For each Activity with a soft keyboard, check that `android:windowSoftInputMode="adjustResize"` is set in the AndroidManifest.xml. DO NOT use `SOFT_INPUT_ADJUST_RESIZE` because it is deprecated. Then, maintain focus on the input field. Choose one:
  - 1. **PREFERRED:** Add `Modifier.fitInside(WindowInsetsRulers.Ime.current)` to the content container. This is preferred over `imePadding()` because it reduces jank and extra padding caused by forgetting to consume insets upstream in the hierarchy.
  - 2. Add `imePadding` to the content container. The padding modifier **MUST** be placed before `Modifier.verticalScroll()`. Do NOT use `Modifier.imePadding()` if the parent already accounts for the IME with `contentWindowInsets` (e.g. `contentWindowInsets =
    WindowInsets.safeDrawing`). Doing so will cause double padding.

### IMEs with Scaffolds code patterns

#### RIGHT

RIGHT because `contentWindowInsets` contains IME insets, which are passed to the
content lambda as `innerPadding`.


```kotlin
// RIGHT
Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .verticalScroll(rememberScrollState())
    ) { /* Content */ }
}
```

<br />

*** ** * ** ***

RIGHT because `fitInside` fits the content to the IME insets regardless of
`contentWindowInsets`.


```kotlin
// RIGHT
Scaffold() { innerPadding ->
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fitInside(WindowInsetsRulers.Ime.current)
            .verticalScroll(rememberScrollState())
    ) { /* Content */ }
}
```

<br />

*** ** * ** ***

RIGHT because the default `contentWindowInsets` does not contain IME insets, and
`imePadding()` applies IME insets:


```kotlin
// RIGHT
Scaffold() { innerPadding ->
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) { /* Content */ }
}
```

<br />

#### WRONG

WRONG because there will be excess padding when the IME opens. IME insets are
applied twice, once with innerPadding, which contains IME insets from the passed
`contentWindowInsets` values, and once with `imePadding`:


```kotlin
// WRONG
Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) { /* Content */ }
}
```

<br />

*** ** * ** ***

WRONG because the IME will cover up the content. Scaffold's default
`contentWindowInsets` does NOT contain IME insets.


```kotlin
// WRONG
Scaffold() { innerPadding ->
    Column(
        modifier = Modifier
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
    ) { /* Content */ }
}
```

<br />

### IMEs without Scaffolds code patterns

#### RIGHT

The following code samples WILL NOT cause excessive padding.


```kotlin
// RIGHT
Box(
    // Insets consumed
    modifier = Modifier.safeDrawingPadding() // or imePadding(), safeContentPadding(), safeGesturesPadding()
) {
    Column(
        modifier = Modifier.imePadding()
    ) { /* Content */ }
}
```

<br />

*** ** * ** ***


```kotlin
// RIGHT
Box(
    // Insets consumed
    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing) // or WindowInsets.ime, WindowInsets.safeContent, WindowInsets.safeGestures
) {
    Column(
        modifier = Modifier.imePadding()
    ) { /* Content */ }
}
```

<br />

*** ** * ** ***


```kotlin
// RIGHT
Box(
    // Insets not consumed, but irrelevant due to fitInside
    modifier = Modifier.padding(WindowInsets.safeDrawing.asPaddingValues()) // or WindowInsets.ime.asPaddingValues(), WindowInsets.safeContent.asPaddingValues(), WindowInsets.safeGestures.asPaddingValues()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .fitInside(WindowInsetsRulers.Ime.current)
    ) { /* Content */ }
}
```

<br />

#### WRONG

The following code sample WILL cause excessive padding because IME insets are
applied twice:


```kotlin
// WRONG
Box(
    // Insets not consumed
    modifier = Modifier.padding(WindowInsets.safeDrawing.asPaddingValues()) // or WindowInsets.ime.asPaddingValues(), WindowInsets.safeContent.asPaddingValues(), WindowInsets.safeGestures.asPaddingValues()
) {
    Column(
        modifier = Modifier.imePadding()
    ) { /* Content */ }
}
```

<br />

## Navigation Bar Contrast \& System Bar Icons

- If the Activity uses `enableEdgeToEdge` from `WindowCompat`, you **MUST** set
  `isAppearanceLightNavigationBars` and `isAppearanceLightStatusBars` to the
  inverse of the device theme for apps that support light and dark theme so the
  system bar icons are legible. It's recommended to do this in your theme file.
  DO NOT do this if the Activities use `enableEdgeToEdge` from `ComponentActivity`
  because it handles the icon colors automatically.


  ```kotlin
  // Only use if calling `enableEdgeToEdge` from `WindowCompat`.
  // Apply to your theme file.
  @Composable
  fun MyTheme(
      darkTheme: Boolean = isSystemInDarkTheme(),
      content: @Composable () -> Unit
  ) {
      val view = LocalView.current
      if (!view.isInEditMode) {
          SideEffect {
              val window = (view.context as? Activity)?.window ?: return@SideEffect
              val controller = WindowCompat.getInsetsController(window, view)

              // Dark icons for Light Mode (!darkTheme), Light icons for Dark Mode
              controller.isAppearanceLightStatusBars = !darkTheme
              controller.isAppearanceLightNavigationBars = !darkTheme
          }
      }

      MaterialTheme(content = content)
  }
  ```

  <br />

- If any screen uses a `Scaffold` or a `NavigationSuiteScaffold` with a bottom
  bar (e.g., `BottomAppBar`, `NavigationBar`), set
  `window.isNavigationBarContrastEnforced = false` in the corresponding Activity
  for SDK 29+. This prevents the system from adding a translucent background to
  the navigation bar, verifying your bottom bar colors extend to the bottom of the
  screen.

## Lists

- Apply inset padding (like `Scaffold`'s `innerPadding`) to the `contentPadding` parameter of scrollable components (e.g. `LazyColumn`, `LazyRow`). DO NOT apply it as a `Modifier.padding()` to the list's parent container, as this clips the content and prevents it from scrolling behind the system bars.
- Create a translucent composable covering the system bar so that the icons are still legible.


```kotlin
class SystemBarProtectionSnippets : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // enableEdgeToEdge sets window.isNavigationBarContrastEnforced = true
        // which is used to add a translucent scrim to three-button navigation
        enableEdgeToEdge()

        setContent {
            MyTheme {
                // Main content
                MyContent()

                // After drawing main content, draw status bar protection
                StatusBarProtection()
            }
        }
    }
}

@Composable
private fun StatusBarProtection(
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(
                with(LocalDensity.current) {
                    (WindowInsets.statusBars.getTop(this) * 1.2f).toDp()
                }
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 1f),
                        color.copy(alpha = 0.8f),
                        Color.Transparent
                    )
                )
            )
    )
}
```

<br />

## Dialogs

If both the following conditions are true, then the Dialog is full screen and
must be made edge-to-edge:
1. The `DialogProperties` contains `usePlatformDefaultWidth = false`.
2. The Dialog calls `Modifier.fillMaxSize()`.

To make a full screen Dialog edge-to-edge, set `decorFitsSystemWindows = false`
in the `DialogProperties`.


```kotlin
Dialog(
    onDismissRequest = { /* Handle dismiss */ },
    properties = DialogProperties(
        // 1. Allows the dialog to span the full width of the screen
        usePlatformDefaultWidth = false,
        // 2. Allows the dialog to draw behind status and navigation bars
        decorFitsSystemWindows = false
    )
) { /* Content */ }
```

<br />

## Checklist

- \[ \] Does every `Activity` call `enableEdgeToEdge()`?
- \[ \] Is `adjustResize` set in the `AndroidManifest.xml`?
- \[ \] Does every `TextField`, `OutlinedTextField`, or `BasicTextField` have a parent with `imePadding()`, `fitInside`, `Modifier.safeDrawingPadding()`, `Modifier.safeContentPadding()`, `Modifier.safeGesturesPadding()`, or `contentWindowInsets` set to `WindowInsets.safeDrawing` or `WindowInsets.ime`?
- \[\] Does the first and last list item draw away from the system bars by passing insets to `contentPadding`?
- \[\] Do FABs draw above the navigation bars by either being inside a Scaffold or by applying `Modifier.safeDrawingPadding()`?
- \[\] Does the project build? Run `./gradlew build` to be sure.
<!-- END_FILE path=android/skills/system/edge-to-edge/SKILL.md -->

<!-- BEGIN_FILE path=android/skills/testing/testing-setup/SKILL.md -->

## File: `android/skills/testing/testing-setup/SKILL.md`

Source: https://raw.githubusercontent.com/android/skills/main/testing/testing-setup/SKILL.md

---
name: testing-setup
description: Analyze and create a testing strategy for Android apps - install testing
  libraries, set up test infrastructure, create harnesses for unit tests, UI tests,
  screenshot tests, and end-to-end tests.
license: Complete terms in LICENSE.txt
metadata:
  author: Google LLC
  last-updated: '2026-12-16'
  keywords:
  - android
  - testing
  - ui tests
  - screenshot tests
  - coverage
---

## Step 1: Analyze the current testing setup

To understand the testing setup of an existing project, look for these
dependencies in the libs.versions.toml file, or build files:

1. Dependency Injection framework used. For example, Hilt, Koin, Anvil, or vanilla Dagger.
2. Unit (local) testing framework this project uses. For example, JUnit4 or JUnit5.
3. Mocking framework (if any) used for unit tests, and for instrumented and UI tests. For example, Mockito or Mockk.
4. Robolectric. Identify which of these three uses apply:
   1. Used in unit tests to have fakes for platform entities
   2. To run behavior UI tests without a device or emulator. For example, used to run Espresso or Compose tests.
   3. To do screenshot testing with Roborazzi
5. Is the app 100% Compose, Views or hybrid?
6. Behavior UI tests:
   1. Compose Tests (`androidx.compose.ui:ui-test-*`)
   2. Espresso Tests for Views. Check for wrappers such as Kaspresso. Dependencies: `androidx.test.espresso:espresso-core`, `androidx.test:runner`, `androidx.test:rules`.
7. Screenshot tests. Identify which of these types the project uses:
   1. Instrumented (device-based). For example, using Dropshots.
   2. Based on Robolectric, so they run locally. For example, using Roborazzi.
   3. Based on LayoutLib, so they run locally. For example, Paparazzi, or the Compose Preview Screenshot Testing tool.
8. End to end tests (also known as Release Candidate tests) always run on device and use high-level frameworks such as UIAutomator, Appium, or Robotium.
9. Generate a Markdown report with the analysis

## Step 2: Set up Dependency Injection frameworks for testing

If there is no Dependency Injection framework, install one: if it's a
multiplatform application, ask the user whether they want to install Koin, or
kotlin-inject. If it's not multiplatform, install Hilt.

Install the testing dependencies (for example `com.google.dagger:hilt-compiler`
that should be applied with a `kspAndroidTest` configuration).

> [!IMPORTANT]
> **Important:** Always consult the documentation of the applicable framework to learn about testing (for example: [Hilt testing guide](references/android/training/dependency-injection/hilt-testing.md), [Koin Instrumented tests](https://insert-koin.io/docs/reference/koin-android/instrumented-testing)).

For instrumented tests, create and configure (by adding
`testInstrumentationRunner` to the build gradle files) a new test runner and
apply the testing rules required by the framework (for example in Hilt, annotate
your test classes with `@HiltAndroidTest` and apply the `HiltAndroidRule`).
Other frameworks use other mechanisms, consult their documentation.

## Step 3: Install frameworks

Unless otherwise specified, respect the current stack of testing frameworks.

If there are no testing frameworks, and the user didn't specify any preference,
install the following:

- JUnit4 for local and instrumented tests
- JaCoCo for test coverage
- For UI tests: if the project has views, Espresso. If it's fully Compose, use the Compose Testing APIs.
- Robolectric to run UI Tests
- Compose Preview Screenshot Testing tool for screenshot tests. Check the
  project's AGP version first, then pick the matching setup and follow it
  strictly:

  - **AGP 9.5.0-alpha03 or higher (recommended):** configure an AGP test suite using `testOptions { screenshotTests.create(...) }`, as described in [Screenshot testing with test suites](references/android/studio/preview/compose-screenshot-testing-with-testsuites.md).
  - **Lower AGP versions:** use the [legacy standalone plugin setup](references/android/studio/preview/compose-screenshot-testing.md) with `com.android.compose.screenshot`, and tell the user it's deprecated. Don't upgrade AGP as part of setting up screenshot tests. Mention that test suites are available on 9.5.0-alpha03 or higher, and leave the upgrade as a separate decision.

  Don't combine both setups in the same module. If the project already uses
  the standalone plugin and its AGP version supports test suites, offer to
  migrate it using the tasks and paths mapping table in
  [Screenshot testing with test suites](references/android/studio/preview/compose-screenshot-testing-with-testsuites.md).
- Dropshots for device screenshot tests

- If a mocking framework is necessary, install Mockk (`io.mockk:mockk`). Do
  not install it unless it is clearly necessary.

If instrumented screenshot tests are requested, install Dropshots.

If end-to-end testing is requested, install UI Automator.

## Step 4: Refactor and create fakes for testing

### **Refactor for unit tests**

In the next sections you'll be asked to create tests. If you have dependencies
on Android framework classes, or entities that are not part of the codebase:

- First, use a fake. If it doesn't exist, create an interface for the class
  and a "Default" implementation with the existing code. Add the Fake version
  to the test sourceset (test or androidTest).

- If not possible to use a fake (example: no access to the class or
  interface), mock the dependencies.

### **Refactor for UI tests**

If you need to fake components to make testing easier and faster and more
reliable, replace slow and problematic dependencies with fakes. Use runtime
fakes using the Dependency Injection framework installed to:

- **Simulate** different scenarios with the user (wrong credentials or a password reset flow), with a server (no connection, server down, or bad JSON from the server) or with a platform component (insufficient permissions, no disk space, no front camera available)
- **Improve** speed and reliability (replacing a database with an in-memory database, replacing a repository with an in-memory fake to avoid hitting the network)

## Step 5: Unit testing

Create a task to add or review unit tests in every file that contains business
logic (ViewModels, Repositories, and database-related classes such as DAOs).
Don't create unit tests for Activities, Compose layouts, or dependency injection
configuration files.

## Step 6: UI testing

Espresso or Compose UI tests live in the `test` sourceset because they will be
run with Robolectric. If instrumented (emulator or device) tests are requested,
put them in the `androidTest` sourceset.

## Step 7: Test databases

If the database is using SQLite (through a library such as Room or SQLDelight),
create instrumented tests using an in-memory database to make sure that they
work with the SQLite engine on device.

## Step 8: Screenshot tests

Regardless of the framework used, screenshot tests focus on two types of tests:

- Screen-level screenshot tests, where each screen is tested in nine different sizes, combining compact, medium and expanded widths (400, 610, 900 dp) and heights (400, 500 and 1000 dp).
- Screen-level variations. Add a mobile (400x500) screenshot of:
  - All the alternative themes, if used.
  - Font scale set to 1.5.
- Component-level screenshot tests, where each component is tested in different themes and font scales.

Behavior isn't tested with screenshots, but do test different common scenarios
if their UIs change a lot depending on the state. For example, test loading
screens by injecting a loading state to the UI or simulating it with a fake.

## Step 9: UI Behavior tests

Test the UI logic using behavior tests, which ensures that the UIs react as
expected when different states are passed, and when user actions are performed.

### **Compose UI behavior tests**

- Use the ComposeTestRule with a `ComponentActivity` to access resources such as strings.
- Always match with semantic matchers first. If the matcher is too complicated to write (using more than three matchers to find a single element), use `testTag`.
- Always verify state restoration.

### **Views (XML) UI behavior tests**

Use Espresso to match views and interact with them.

## Step 10: Navigation tests

Create a test suite to verify navigation logic. Include:

- Back handling
- Deeplinks
- Special patterns like "exit through home" with multiple backstacks.

## Step 11: Simulate different window sizes and settings

For Compose layouts, use `DeviceConfigurationOverride` described in "[UI testing
common patterns](references/android/develop/ui/compose/testing/common-patterns.md)" to simulate different window sizes, font scales

## Step 12: End-to-end tests

Create a low number (about 5% of all tests) of end-to-end tests that cover big
user journeys. Use Compose Test APIs or Espresso for that. If you have to access
platform features such as notifications or system UI, use UI Automator.

If you need to take screenshots of the app running in a device, use
[Dropshots](https://raw.githubusercontent.com/dropbox/dropshots/refs/heads/main/README.md). You need a device for screenshot tests when verifying
interaction with the system UI (examples: edge-to-edge rendering, notifications,
picture-in-picture)

## Step 13: Instrumented Screenshot tests

Install the `com.dropbox.dropshots` plugin in the module and a `Dropshots()`
JUnit Rule. Create a new instrumented screenshot test for one of the app's
features.

## Step 14: Install JaCoCo

Install JaCoCo for local testing code coverage.

- Add the `jacoco` plugin to each module that contains tests.

## Final touches

- Ask whether to document the findings of the analysis and the changes applied
  to the testing strategy. If the user agrees:

  - If there is an AGENTS.md file present in the project, update it with any
    changes you've made to the testing strategy.

  - If there is no AGENTS.md file, create a new file (docs/testing.md) with
    a description of the testing strategy, including the commands needed to
    run every type of test and where the screenshot reference files live.
    Also create a new AGENTS.md file in the root and create a link to
    docs/testing.md.
<!-- END_FILE path=android/skills/testing/testing-setup/SKILL.md -->

<!-- BEGIN_FILE path=chrisbanes/skills/skills/compose-component-design/SKILL.md -->

## File: `chrisbanes/skills/skills/compose-component-design/SKILL.md`

Source: https://raw.githubusercontent.com/chrisbanes/skills/main/skills/compose-component-design/SKILL.md

---
name: compose-component-design
description: Use when designing or reviewing reusable Jetpack Compose component APIs with modifier parameters, root layout placement, caller-provided variable content, primitive content parameters, optional content, or boolean shape flags.
---

# Compose component design

## Core principle

Make reusable components caller-placeable and caller-composable: the component
owns its invariant structure while callers retain placement, content, and
policy choices that vary by use.

## Procedure

1. State the requested API concern and keep the edit within it. A focused slot
   review does not authorize unrelated modifier, naming, or cleanup changes.
2. State the component's invariant visual structure and identify every varying
   region, placement concern, and policy choice. In a broad API review, inventory
   all rendered regions, including hard-coded text or icons, before deciding
   which are fixed semantic content and which vary by caller. When the request
   names more than one concern, report each one; do not stop after the first
   valid modifier or slot finding.
3. When root placement is part of the requested work or a broad component API
   design, accept and apply a caller modifier at the component root unless a
   concrete API boundary makes another placement correct. With conditional
   roots, apply it to every branch root rather than merging branches into one
   wrapper.
4. Represent caller-controlled, unconstrained visual regions with slots rather
   than proliferating primitive content parameters or Boolean shape flags.
   Keep semantic and design-system constraints as primitive parameters.
5. Keep simple conditional structure inline; extract only a coherent reusable
   contract.
6. Read the relevant focused reference below before editing public signatures.
7. In a review, give a separate finding for each requested concern. For
   variable content, name the region and its current input, choose a semantic
   value or caller slot, and explain which caller variation supports that
   choice. For an optional slot, account for what omission does to layout.
   Finish with no edit when
   the existing API already satisfies the requested concern. Otherwise finish
   when callers can position the component, supply variable content, and
   understand ownership without hidden switches.

## Topic router

| Signal | Read |
|---|---|
| Modifier parameter, root layout placement, modifier ordering, or conditional layout wrappers | [Modifier and layout](references/modifier-layout.md) |
| Caller-controlled variable visual regions, optional content, primitive content parameters, or Boolean shape flags | [Slot APIs](references/slot-apis.md) |
| Animation belongs to the public component contract | [Compose animations](../compose-animations/SKILL.md) |
| State ownership changes while designing the component | [Compose state and effects](../compose-state-and-effects/SKILL.md) |
| Semantics or screenshot coverage is needed | [Compose UI testing patterns](../compose-ui-testing-patterns/SKILL.md) |
<!-- END_FILE path=chrisbanes/skills/skills/compose-component-design/SKILL.md -->

<!-- BEGIN_FILE path=chrisbanes/skills/skills/compose-focus-navigation/SKILL.md -->

## File: `chrisbanes/skills/skills/compose-focus-navigation/SKILL.md`

Source: https://raw.githubusercontent.com/chrisbanes/skills/main/skills/compose-focus-navigation/SKILL.md

---
name: compose-focus-navigation
description: Use when writing or reviewing Jetpack Compose UI for TV, keyboard, desktop, accessibility focus, D-pad navigation, FocusRequester, focusProperties, key events, or initial focus behavior.
---

# Compose: focus navigation

## Core principle

Focus is stateful UI behavior: make targets and exceptional edges explicit, then drive and verify it through the user's keyboard, D-pad, or remote input.

## Procedure

1. Start with components that already participate in focus. Add a hook only for a requested behavior:

| Need | Add |
|---|---|
| Normal button/text field/clickable focus | Nothing extra; use the focusable component |
| Programmatic initial/restored focus | `FocusRequester` + `Modifier.focusRequester(...)` |
| Visual or state reaction to focus changes | `Modifier.onFocusChanged { ... }` |
| Custom interactive surface that is not already focusable | `Modifier.focusable()` plus role/semantics as appropriate |

2. Request initial or restored focus from `LaunchedEffect`, keyed to the condition that makes the target present. For lazy content, keep requesters by stable item id and request only after the item is composed. Inside `AnimatedContent`, use the content lambda's target consistently for rendered identity, tags, requester ownership, and the effect key; captured outer state gives outgoing and incoming content the same identity.
   For a body-level `requestFocus()` finding, show the replacement call in a
   `LaunchedEffect(key)` keyed to target availability or in the relevant user
   event handler. State when that boundary issues the request.
3. Keep default spatial search unless a concrete edge, jump, or trap is wrong. Encode only those exceptions with `focusProperties`.
4. Handle keys only for behavior that is not normal click or traversal. Consume exactly the handled event; throttle rapid D-pad work at its expensive owner, not across the screen.
5. Restore by semantic identity after refresh: retain the focused id when it exists, otherwise choose a deterministic fallback.
6. Test with one concrete key/D-pad interaction and focused semantics. When the behavior under review is user-triggered, do not substitute direct state mutation or leave the input conditional. Use screenshots only for the focus appearance.
7. Finish when all intentional targets and exceptional edges are encoded, loading/refresh behavior has a stable focus policy, and tests use the same input model as users.

Use the same remembered requester on the target and in the effect that runs
after the target enters composition. Add `onFocusChanged` when the UI needs
to observe focus:

```kotlin
val requester = remember { FocusRequester() }

Button(
    onClick = onClick,
    modifier = Modifier
        .focusRequester(requester)
        .onFocusChanged { state -> isFocused = state.isFocused },
) {
    Text("Play")
}

LaunchedEffect(requester) {
    requester.requestFocus()
}
```

If the target appears after loading, key the request to the condition:

```kotlin
LaunchedEffect(items.isNotEmpty()) {
    if (items.isNotEmpty()) {
        firstItemRequester.requestFocus()
    }
}
```

Use `focusProperties` only when default spatial search is wrong:

```kotlin
Modifier.focusProperties {
    up = headerRequester
    down = firstRowRequester
    left = FocusRequester.Cancel
}
```

Too many hard-coded links create stale focus graphs. For special key behavior, consume only the handled event:

```kotlin
Modifier.onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
        onBack()
        true
    } else {
        false
    }
}
```

Test focus through user input:

```kotlin
composeTestRule.onNodeWithTag("screen").performKeyInput {
    pressKey(Key.DirectionDown)
}

composeTestRule.onNodeWithTag("play-button").assertIsFocused()
```

Broader test-shape choices are in [Compose UI testing patterns](../compose-ui-testing-patterns/SKILL.md).
<!-- END_FILE path=chrisbanes/skills/skills/compose-focus-navigation/SKILL.md -->

<!-- BEGIN_FILE path=chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md -->

## File: `chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md`

Source: https://raw.githubusercontent.com/chrisbanes/skills/main/skills/compose-ui-testing-patterns/SKILL.md

---
name: compose-ui-testing-patterns
description: Use when writing or reviewing Jetpack Compose UI tests, screenshot tests or baseline-recording evidence, previews, semantics assertions, fake image loading, keyboard input, focus assertions, interaction state (hover/pressed/focused), or tests for plain state-driven UI composables.
---

# Compose: UI testing patterns

## Core principle

Test the smallest UI contract that proves the behavior. Prefer plain state-driven UI tests with callbacks. Add integration only when lifecycle, navigation, DI, or platform behavior is the thing under test.

## Procedure

1. State the behavior and test concern the task asks you to prove.
2. Inspect the existing test against that concern and choose the smallest
   sufficient seam from the table below.
3. Keep focused edits within the requested test concern. Do not move test-only
   helpers into production or broaden production APIs unless that production
   boundary is itself under test.
4. Drive controlled state or input, synchronize through Compose when needed,
   and assert an observable semantic, visual, or callback result.
5. Finish with no edit when the existing test already uses the narrowest valid
   seam and proves the requested behavior.

## Test target choice

| What you need to prove | Test shape |
|---|---|
| Text, buttons, conditional content, loading/error states, click/input callbacks | Plain UI Compose test |
| Focus navigation or keyboard behavior | Compose test with key input |
| Visual layout, clipping, elevation, typography, image composition | Screenshot test |
| State holder updates UI correctly | State holder/unit test plus one wiring smoke test |
| Hover, pressed, focused, dragged interaction state | Plain UI test with MutableInteractionSource |
| Navigation, lifecycle, DI integration | Integration test |
| Critical flow that depends on the installed build or crosses an app, process, or OS boundary | Focused device smoke test or end-to-end test, outside this skill |

Keep an existing cheaper regression for the contract it already proves.
For a real permission flow, retain the `createComposeRule` denied-state
assertion and add a device check for the Android dialog and the result the
OS delivers to the app. For R8-sensitive startup, retain the debug integration
test and add startup on the optimized artifact. `StateRestorationTester`
proves the local Compose save-and-restore round trip. Use an installed test
when actual activity callbacks, process death, or OS restoration are part
of the required behavior.

## Plain UI and callback tests

Render the plain composable with controlled state and callbacks. Find nodes by
visible text or semantics. Use a tag when text is absent or ambiguous. Assert
enabled, selected, focused or toggled semantics directly, and use
`assertDoesNotExist` for absence. Capture callback arguments to prove wiring:

```kotlin
var selectedId: String? = null

composeTestRule.setContent {
    ItemList(
        items = listOf(ItemUi("movie-1", "Movie")),
        onItemClick = { selectedId = it },
    )
}

composeTestRule.onNodeWithText("Movie").performClick()

assertThat(selectedId).isEqualTo("movie-1")
```

Assert a plain captured value immediately after the action. Use `runOnIdle`
when the result depends on snapshot state, recomposition or queued work.
Use `waitForIdle` or a bounded `waitUntil` for a real asynchronous condition.
Leave clock auto-advance on unless testing a particular frame. With
`mainClock.autoAdvance = false`, advance to that frame once before its
assertions. Avoid `Thread.sleep`.

## Interaction, keyboard and focus

For hover, press, focus or drag **interaction state**, read the
[interaction-state procedure](references/interaction-state.md) before writing
or reviewing the test. It uses direct, injected interactions.

For **keyboard or D-pad navigation**, send keys and assert focused semantics.
If the composable has no input surface that can change the state, identify the
missing host or parent before proposing a test. For focus graphs, restoration
and key handlers, see [focus navigation](../compose-focus-navigation/SKILL.md).

## Screenshots and images

Use screenshots for visual contracts such as spacing, clipping, typography,
image composition or focus highlights. Fix data, time and animation progress.
Use a local painter or bitmap when appearance matters. When testing which
image was requested, use a fake loader and assert the requested model.

When a named preset or default intentionally changes, keep it in the test and
update its baseline. Keep an explicit fixed value when that geometry is the
contract. Preserve assertions and tolerances unless a separate change justifies
altering them.

For a recording claim, report three checks separately: the actual comparison
result, whether recording wrote the exact output path declared by the test,
and the observed baseline diff. Quote the reported comparison status and
name the literal output path even when absent. A passing comparison can
leave the artifact and baseline untouched. For a findings-only review, stop
at missing evidence. Keep tool-specific commands in the repository runbook.
<!-- END_FILE path=chrisbanes/skills/skills/compose-ui-testing-patterns/SKILL.md -->

<!-- BEGIN_FILE path=chrisbanes/skills/skills/simplify-changes/SKILL.md -->

## File: `chrisbanes/skills/skills/simplify-changes/SKILL.md`

Source: https://raw.githubusercontent.com/chrisbanes/skills/main/skills/simplify-changes/SKILL.md

---
name: simplify-changes
description: Use when the user asks to simplify changed code, clean up a specific implementation, or identify worthwhile simplifications.
---

# Simplify changes

Keep cleanups that preserve behavior and have a concrete benefit. An edit is
complete when the lead has verified that behavior.

1. **Read the request.** Report by default, including for bare `$simplify-changes`,
   requests for ideas or a focus alone. “Simplify this diff” or “clean this
   up” authorizes local edits. “Report only” always wins.
2. **Select the target.** Honor a supplied path, diff, commit range, PR or MR.
   Otherwise review staged, unstaged and non-ignored untracked changes together.
   On a clean worktree, diff from the merge base with the known target branch.
   Ask if the base is unclear. Stop if the selected diff is empty.
3. **Review in parallel.** [Brief four read-only reviewers](../delegation/references/subagent-selection.md#handoff-brief)
   on the same target. Have one look for existing helpers to reuse, one for
   simpler logic, one for wasted work, and one for places where adding or
   removing an abstraction would clarify the code.
   “Focus on X” sets a priority. “Only X” limits findings and edits to X.
   If reviewers are unavailable or fail to start, continue solo through
   reconciliation, authorized edits, and the focused verification step.
   Cover any missing review concerns yourself. Briefly state who reviewed the
   change and what you checked across the four concerns when using this fallback.
4. **Reconcile findings.** Check proposals against callers and edge cases.
   Merge duplicates and drop speculative gains or shorter but less readable
   rewrites. If none qualify, finish in one sentence. For a report, give each
   finding's location, proposed edit and benefit.
5. **Edit.** In edit mode, identify the focused test command for the affected
   behavior before making accepted edits yourself.
   Inspect the final diff and repair or undo any behavior change.
6. **Run the tests.** In edit mode, run the existing focused tests for the edited
   behavior yourself before replying, including after a solo review. Use the
   project's test command or identify the runner from the test file. If a test
   fails, repair or undo the edit and rerun it. Report the command and result,
   or the specific blocker.
<!-- END_FILE path=chrisbanes/skills/skills/simplify-changes/SKILL.md -->

<!-- BEGIN_FILE path=liuyi0808/android-review/skills/security-audit/SKILL.md -->

## File: `liuyi0808/android-review/skills/security-audit/SKILL.md`

Source: https://raw.githubusercontent.com/liuyi0808/android-review/main/skills/security-audit/SKILL.md

---
name: security-audit
description: >-
  Android application security audit based on OWASP MASVS v2.0 and Kotlin secure
  coding practices. Use when: writing or reviewing code involving sensitive data
  storage (SharedPreferences, Room), cryptography (encryption keys, Keystore),
  authentication (biometrics, token management), network security (TLS, cert pinning),
  WebView hardening, Content Provider security, reverse engineering resilience
  (root detection, tamper detection), or user privacy (data minimization, consent).
---

# Android Security Audit Skill (OWASP MASVS v2.0)

Comprehensive security audit guidance covering all 8 MASVS categories with Kotlin code examples, anti-patterns, and actionable checklists.

**Reference**: [OWASP MASVS v2.0](https://mas.owasp.org/MASVS/)

---

## Audit Output Format

Report findings using this template:

```
### [SEVERITY] Finding Title

**Category**: MASVS-STORAGE | CRYPTO | AUTH | NETWORK | PLATFORM | CODE | RESILIENCE | PRIVACY
**Severity**: CRITICAL | HIGH | MEDIUM | LOW | INFO
**File**: path/to/file.kt:LineNumber
**CWE**: CWE-XXX

**Description**: What the vulnerability is and why it matters.
**Evidence**:
```kotlin
// Vulnerable code snippet
```
**Impact**: What an attacker could achieve.
**Remediation**:
```kotlin
// Fixed code
```
**References**: OWASP MASVS-XXXX, MSTG-XXXX-XXX
```

| Severity | Definition | Example |
|---|---|---|
| **CRITICAL** | Immediate exploitation, data breach likely | Hardcoded API keys, disabled TLS |
| **HIGH** | Exploitation feasible, significant impact | Missing pinning, plaintext storage |
| **MEDIUM** | Requires conditions, moderate impact | Missing root detection, verbose logs |
| **LOW** | Minor improvement, limited impact | Missing `FLAG_SECURE` |
| **INFO** | Best practice recommendation | Code style |

---

## Reference Guide — Load on Demand

Each reference file contains Bad/Good code examples, anti-pattern tables, and detailed checklists. **Read the relevant file when auditing that category.**

| # | Reference File | MASVS Category | When to Load |
|---|---------------|----------------|-------------|
| 1 | [references/storage.md](references/storage.md) | MASVS-STORAGE | SharedPreferences, file storage, backups, logs |
| 2 | [references/crypto.md](references/crypto.md) | MASVS-CRYPTO | Encryption keys, Keystore, algorithms, IVs |
| 3 | [references/auth.md](references/auth.md) | MASVS-AUTH | Biometrics, tokens, session management |
| 4 | [references/network.md](references/network.md) | MASVS-NETWORK | TLS, cert pinning, cleartext traffic |
| 5 | [references/platform.md](references/platform.md) | MASVS-PLATFORM | Intents, WebView, Content Providers |
| 6 | [references/code.md](references/code.md) | MASVS-CODE | Build config, R8, logging, debug artifacts |
| 7 | [references/resilience.md](references/resilience.md) | MASVS-RESILIENCE | Root detection, tamper detection, obfuscation |
| 8 | [references/privacy.md](references/privacy.md) | MASVS-PRIVACY | Data minimization, consent, GDPR/CCPA |

---

## 10 Common Android Security Anti-Patterns

1. **Hardcoded Secrets** - API keys/tokens in source or `strings.xml`. Extractable via `jadx`.
2. **Disabled Certificate Validation** - Custom `TrustManager`/`HostnameVerifier` accepting all. MITM.
3. **Plaintext Data Storage** - Tokens/PII in unencrypted SharedPreferences/SQLite/external storage.
4. **Exported Components Without Protection** - `exported="true"` without permissions. Any app can invoke.
5. **Insecure WebView** - `allowFileAccessFromFileURLs` + untrusted URLs. Local file theft, XSS.
6. **Biometric Bypass (No CryptoObject)** - Callback-only auth bypassable via Frida.
7. **Logging Sensitive Data** - `Log.d()` with tokens/PII in production. Readable via `adb logcat`.
8. **Deprecated Crypto** - MD5, DES, ECB, `java.util.Random`. Known practical attacks.
9. **Implicit Broadcasts with Sensitive Data** - Any app can intercept. Use explicit intents.
10. **No Integrity Verification** - No signature check, root detection, or Play Integrity. Trivial repackaging.

---

## Summary Checklist

### MASVS-STORAGE (7 items)
- [ ] S1: No plaintext passwords/tokens in SharedPreferences
- [ ] S2: EncryptedSharedPreferences for sensitive data
- [ ] S3: EncryptedFile for sensitive files; no external storage
- [ ] S4: No sensitive data in logs, clipboard, or backups
- [ ] S5: `allowBackup="false"` and `FLAG_SECURE` on sensitive screens
- [ ] S6: Database encryption for sensitive records
- [ ] S7: Keyboard suggestions disabled on sensitive fields

### MASVS-CRYPTO (6 items)
- [ ] C1: No hardcoded encryption keys, IVs, or salts
- [ ] C2: AES-256-GCM; keys in Android Keystore
- [ ] C3: RSA >= 2048; no MD5/SHA-1/DES/3DES/RC4
- [ ] C4: Unique IV per operation; `SecureRandom` only
- [ ] C5: PBKDF2/Argon2/scrypt for key derivation
- [ ] C6: No keys in `strings.xml` or `BuildConfig`

### MASVS-AUTH (6 items)
- [ ] A1: Biometric uses CryptoObject; BIOMETRIC_STRONG required
- [ ] A2: Short-lived access tokens (15-60 min)
- [ ] A3: Refresh tokens encrypted and rotated
- [ ] A4: Session invalidated on logout
- [ ] A5: Failed login rate limiting
- [ ] A6: Password fields disable autocomplete

### MASVS-NETWORK (6 items)
- [ ] N1: `cleartextTrafficPermitted="false"`
- [ ] N2: Certificate pinning with backup pins
- [ ] N3: No custom TrustManager/HostnameVerifier bypasses
- [ ] N4: TLS 1.2+ enforced
- [ ] N5: No sensitive data in URL parameters
- [ ] N6: API keys in headers, not URLs

### MASVS-PLATFORM (7 items)
- [ ] P1: Exported components have permissions or validation
- [ ] P2: Intent extras validated (type, range, allowlist)
- [ ] P3: PendingIntent uses FLAG_IMMUTABLE
- [ ] P4: Content Providers unexported; parameterized queries
- [ ] P5: WebView file access disabled; domain-restricted
- [ ] P6: `@JavascriptInterface` input validated
- [ ] P7: No implicit broadcasts with sensitive data

### MASVS-CODE (7 items)
- [ ] Q1: R8/ProGuard and resource shrinking enabled
- [ ] Q2: `isDebuggable = false` for release
- [ ] Q3: No `Log.d()`/`Log.v()` without `BuildConfig.DEBUG` guard
- [ ] Q4: No test code in release APK
- [ ] Q5: Dependency vulnerability scanning configured
- [ ] Q6: StrictMode in debug only
- [ ] Q7: Stack traces not exposed to users

### MASVS-RESILIENCE (6 items)
- [ ] R1: Multi-signal root detection
- [ ] R2: Debugger detection on sensitive operations
- [ ] R3: Runtime APK signature verification
- [ ] R4: Play Integrity API integrated
- [ ] R5: Code obfuscation and string encryption
- [ ] R6: Frida/Xposed and emulator detection

### MASVS-PRIVACY (6 items)
- [ ] V1: Data minimization enforced
- [ ] V2: Granular consent before collection
- [ ] V3: Purpose limitation enforced
- [ ] V4: Full data deletion supported (GDPR/CCPA)
- [ ] V5: No device identifiers without consent
- [ ] V6: Third-party SDKs audited; privacy policy in-app

**Total: 51 checklist items across 8 MASVS categories.**

---

## References

- [OWASP MASVS v2.0](https://mas.owasp.org/MASVS/)
- [OWASP MASTG](https://mas.owasp.org/MASTG/)
- [Android Security Best Practices](https://developer.android.com/privacy-and-security/security-tips)
- [Android Keystore System](https://developer.android.com/privacy-and-security/keystore)
- [Network Security Configuration](https://developer.android.com/privacy-and-security/security-config)
- [BiometricPrompt](https://developer.android.com/identity/sign-in/biometric-auth)
- [Play Integrity API](https://developer.android.com/google/play/integrity)

---

*Security is not a feature you bolt on at the end. It is a property of the system designed in from day one. Every line handling sensitive data, network communication, or platform interaction is an attack surface. Treat it accordingly.*

*For Google Play policy compliance, see the `play-store` skill.*
<!-- END_FILE path=liuyi0808/android-review/skills/security-audit/SKILL.md -->

<!-- BEGIN_FILE path=skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md -->

## File: `skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md`

Source: https://raw.githubusercontent.com/skydoves/android-testing-skills/main/compose/debug/enabling-accessibility-checks/SKILL.md

---
name: enabling-accessibility-checks
description: Use this skill to enable Espresso's `AccessibilityValidator` against the Compose semantics tree via `enableAccessibilityChecks(...)` from `androidx.compose.ui:ui-test-accessibility` (for `ComposeUiTest`) or `androidx.compose.ui:ui-test-junit4-accessibility` (for `ComposeTestRule` / `AndroidComposeTestRule`). Covers the API surface, the auto-check after every UI-mutating action (`performMultiModalInput` is the lone exception), the manual `tryPerformAccessibilityChecks()` entry point, sharing the validator with Espresso via `AccessibilityChecks.enable()`, the API 34+ requirement, and the Robolectric inconclusive behavior (logs a `Log.w` warning and still installs the validator, but Robolectric does not faithfully drive accessibility services — b/332778271). Use when the developer asks "how do I enable a11y checks in a Compose test", "AccessibilityChecks.enable", "AccessibilityValidator throws on click", "robolectric a11y not supported", or "ComposeTestRule IllegalStateException".
license: Apache-2.0. See LICENSE for complete terms.
metadata:
  author: Jaewoong Eum (skydoves)
  keywords:
  - jetpack-compose
  - ui-testing
  - accessibility
  - enableAccessibilityChecks
  - AccessibilityValidator
  - tryPerformAccessibilityChecks
  - api-34
  - robolectric
  - espresso-a11y-interop
---

# Enabling Accessibility Checks — Espresso's `AccessibilityValidator` on the Compose Tree

The Compose accessibility test artifacts wire Espresso's `AccessibilityValidator` (from `com.google.android.apps.common.testing.accessibility.framework.integrations.espresso`) into the Compose action pipeline. Once enabled, every action that mutates the UI (`performClick`, `performScrollTo*`, `performTextInput`, …) runs the validator against the underlying View first. Two distinct artifacts cover two test entry points (`ComposeUiTest` and `ComposeTestRule`), with one stable and one experimental. Real device + API 34+ for meaningful results — on Robolectric the validator is still installed but a `Log.w` warning is emitted and any pass is inconclusive (Robolectric does not faithfully drive the accessibility services).

## When to use this skill

- The developer is adding accessibility regression coverage to a Compose-only screen.
- A reviewer asks for an a11y test that fails the build when contrast / touch-target / label rules regress.
- The developer mentions "AccessibilityChecks.enable", "AccessibilityValidator", or "Compose accessibility validator".
- A hybrid Compose + Views screen needs a single shared `AccessibilityValidator` between Espresso and Compose.
- The developer's a11y check appears to do nothing on Robolectric (the `Log.w` warning explains why).

## When NOT to use this skill

- The check fails because of a bad finder, not an a11y violation. Use `../printing-the-semantics-tree/SKILL.md`.
- The test runs on Robolectric (host JVM). Cited limitation at `compose/ui/ui-test-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/accessibility/ComposeUiTestExt.android.kt:50-53`. Move the test to `androidDeviceTest` and a real device API 34+ — see `../../setup/setting-up-host-vs-device-tests/SKILL.md`.
- The test target API is below 34. The annotation `@RequiresApi(34)` makes calls fail to compile on lower minSdk. Use `@SdkSuppress(minSdkVersion = 34)` on the test method and skip on older devices.
- The user wants semantics test coverage (roles, content descriptions, click actions). Use `../../assertions/asserting-node-state-and-text/SKILL.md`.

## Prerequisites

- Real Android device (or emulator) running API **34+** (Android U).
- One of:
  - `androidx.compose.ui:ui-test-accessibility` on `androidTestImplementation` — extends `ComposeUiTest`. `@RequiresApi(34) @ExperimentalTestApi`. Needs `@OptIn(ExperimentalTestApi::class)`.
  - `androidx.compose.ui:ui-test-junit4-accessibility` on `androidTestImplementation` — extends `AndroidComposeTestRule` and `ComposeTestRule`. `@RequiresApi(34)` only — NOT experimental.
- The test class skeleton from `../../patterns/structuring-a-compose-test/SKILL.md`.

## Workflow

- [ ] **1. Enable checks once per test (or in `@Before`).** API for `AndroidComposeTestRule`:

```kotlin
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator

@Before
fun before() {
    rule.enableAccessibilityChecks()      // default: AccessibilityValidator().setRunChecksFromRootView(true)
}
```

Default-validator signature, cited at `compose/ui/ui-test-junit4-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/junit4/accessibility/AndroidComposeTestRuleExt.android.kt:44-49`:

```kotlin
@RequiresApi(34)
public fun <R : TestRule, A : ComponentActivity> AndroidComposeTestRule<R, A>.enableAccessibilityChecks(
    accessibilityValidator: AccessibilityValidator =
        AccessibilityValidator().setRunChecksFromRootView(true),
)
```

For `ComposeUiTest` (e.g. inside `runComposeUiTest { }`), the equivalent lives in `androidx.compose.ui.test.accessibility` and requires `@OptIn(ExperimentalTestApi::class)`:

```kotlin
@OptIn(ExperimentalTestApi::class)
@Test
fun runs() = runAndroidComposeUiTest<ComponentActivity> {
    enableAccessibilityChecks()
    onNodeWithText("Submit").performClick()
}
```

Cited from `compose/ui/ui-test-accessibility/samples/src/main/java/androidx/compose/ui/test/accessibility/samples/AccessibilityChecksSamples.kt:42-61`.

- [ ] **2. Configure stricter modes via the `AccessibilityValidator` itself.** Pass a custom validator to flip the threshold from WARNING-only to ERROR.

```kotlin
val validator = AccessibilityValidator().apply {
    setThrowExceptionFor(AccessibilityCheckResultType.ERROR)
}
rule.enableAccessibilityChecks(validator)
```

Cited from `AccessibilityChecksSamples.kt:68-82`.

- [ ] **3. Auto-checks fire before every UI-mutating action.** Cited at `compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/Actions.kt:79, 160, 189, 236, 402, 451, 496, 535, 697, 780, 948` — `tryPerformAccessibilityChecks()` is invoked at the top of `performClick`, `performScrollTo`, `performScrollToIndex/Key/Node`, `performTouchInput`, `performMouseInput`, `performKeyInput`, `performTrackpadInput`, `performRotaryScrollInput`, `performIndirectPointerInput`, `performFirstLinkClick`, and the text-action family. **`performMultiModalInput` does NOT auto-check** (`Actions.kt:582`); the developer must call `tryPerformAccessibilityChecks()` explicitly. `requestFocus()` (Actions.kt:600-601) goes through `performSemanticsAction` and likewise does NOT auto-check — call `tryPerformAccessibilityChecks()` after focusing if accessibility coverage matters there.

- [ ] **4. Run a check manually when needed (for `performMultiModalInput`, or to gate a phase).**

```kotlin
rule.onRoot().tryPerformAccessibilityChecks()
```

Cited from `AccessibilityChecksSamples.kt:53`.

- [ ] **5. Share the validator with Espresso for hybrid Compose + View screens.** `AccessibilityChecks.enable()` returns the same validator instance Espresso uses; pass it to Compose so both layers report against one configuration.

```kotlin
import androidx.test.espresso.accessibility.AccessibilityChecks

@OptIn(ExperimentalTestApi::class)
@Test
fun hybrid() = runAndroidComposeUiTest<ComponentActivity> {
    val validator = AccessibilityChecks.enable()
    enableAccessibilityChecks(validator)
}
```

Cited from `AccessibilityChecksSamples.kt:88-98`.

- [ ] **6. Disable checks when leaving an isolated phase.**

```kotlin
rule.disableAccessibilityChecks()
```

Cited at `AndroidComposeTestRuleExt.android.kt:71-75`.

- [ ] **7. Use the `ComposeTestRule` overload only when the rule is concretely an `AndroidComposeTestRule`.** Cited at `compose/ui/ui-test-junit4-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/junit4/accessibility/ComposeTestRuleExt.android.kt:38-49`. Non-Android rules throw `NotImplementedError`:

```text
Enabling accessibility checks is currently only supported for AndroidComposeTestRule.
If you have a custom ComposeTestRule implementation that wraps an AndroidComposeTestRule,
directly call enableAccessibilityChecks on the AndroidComposeTestRule instead
```

## Patterns

### Pattern: enabling on Robolectric — inconclusive results

```kotlin
// WRONG (assertion is meaningless under Robolectric)
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class MyA11yTest {
    @get:Rule val rule = createComposeRule(StandardTestDispatcher())

    @Test fun checks() {
        rule.enableAccessibilityChecks()                      // logs Log.w; validator IS installed
        rule.setContent { /* contrast violation */ }
        rule.onNodeWithTag("submit").performClick()           // may PASS, may FAIL — inconclusive
    }
}
// WRONG because: HasRobolectricFingerprint = (Build.FINGERPRINT.lowercase() == "robolectric")
// triggers a Log.w but the validator is STILL installed (ComposeUiTestExt.android.kt:50-61
// AND AndroidComposeTestRuleExt.android.kt:50-64). Robolectric does not faithfully drive
// the accessibility services, so any result is inconclusive. Tracking bug: b/332778271.
// Run accessibility checks ONLY on a real device API 34+ for trustworthy results.
```

```kotlin
// RIGHT — move the test to androidDeviceTest and run on a real device API 34+
@MediumTest
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class MyA11yTest {
    @get:Rule val rule = createComposeRule(StandardTestDispatcher())

    @Before fun before() { rule.enableAccessibilityChecks() }

    @Test fun submitPassesA11y() {
        rule.setContent { MyScreen() }
        rule.onNodeWithTag("submit").performClick()
    }
}
```

### Pattern: `performMultiModalInput` skips the auto-check

```kotlin
// WRONG
@Test
fun multiModal() {
    rule.enableAccessibilityChecks()
    rule.setContent { MyScreen() }
    rule.onNodeWithTag("canvas").performMultiModalInput {
        touch { down(center); up() }
        key  { pressKey(Key.Enter) }
    }
    // No a11y check ran for this action — Actions.kt:582 omits tryPerformAccessibilityChecks().
}
```

```kotlin
// RIGHT
@Test
fun multiModal() {
    rule.enableAccessibilityChecks()
    rule.setContent { MyScreen() }
    rule.onNodeWithTag("canvas").performMultiModalInput { … }
    rule.onRoot().tryPerformAccessibilityChecks()             // explicit
}
```

### Pattern: `ComposeTestRule` (non-Android) overload throws

```kotlin
// WRONG
val rule: ComposeTestRule = MyCustomRuleThatWrapsAndroid()
rule.enableAccessibilityChecks()                              // throws NotImplementedError
// WRONG because: only AndroidComposeTestRule is supported. Cited at
// ComposeTestRuleExt.android.kt:38-49.
```

```kotlin
// RIGHT — call on the underlying AndroidComposeTestRule
val rule = AndroidComposeTestRule(/* … */)
rule.enableAccessibilityChecks()
```

### Pattern: shared validator with Espresso

```kotlin
// RIGHT
@OptIn(ExperimentalTestApi::class)
@Test
fun shared() = runAndroidComposeUiTest<ComponentActivity> {
    val validator = AccessibilityChecks.enable().apply {
        setThrowExceptionFor(AccessibilityCheckResultType.ERROR)
    }
    enableAccessibilityChecks(validator)
    onNodeWithText("Submit").performClick()
}
```

## Mandatory rules

- **MUST** target real device API 34+ for any test that calls `enableAccessibilityChecks`. **MUST NOT** rely on the check producing meaningful results under Robolectric — `Build.FINGERPRINT.lowercase() == "robolectric"` triggers `Log.w("...", "Accessibility checks are currently not supported by Robolectric")` (`ComposeUiTestExt.android.kt:50-53`, `AndroidComposeTestRuleExt.android.kt:50-56`), and the validator is still installed but cannot rely on the accessibility services Robolectric does not faithfully emulate. Treat any pass under Robolectric as inconclusive. Tracking bug: b/332778271.
- **MUST** prefer `androidx.compose.ui:ui-test-junit4-accessibility` (stable) when the rule entry point is used; **MUST** apply `@OptIn(ExperimentalTestApi::class)` when using `androidx.compose.ui:ui-test-accessibility` against `ComposeUiTest`.
- **MUST** call `tryPerformAccessibilityChecks()` manually after `performMultiModalInput { … }` and after `requestFocus()` if the test wants validation for those actions — `Actions.kt:582` omits the auto-check for `performMultiModalInput`, and `requestFocus()` (Actions.kt:600-601) routes through `performSemanticsAction` which likewise does not auto-check.
- **MUST NOT** call `enableAccessibilityChecks` on a `ComposeTestRule` that is not also an `AndroidComposeTestRule`. The non-Android overload throws `NotImplementedError` (`ComposeTestRuleExt.android.kt:38-49`).
- **PREFERRED:** raise the threshold to `AccessibilityCheckResultType.ERROR` via `AccessibilityValidator().setThrowExceptionFor(...)` so violations fail the test instead of merely logging.
- **PREFERRED:** in hybrid Compose + Views suites, share one `AccessibilityValidator` via `AccessibilityChecks.enable()` and pass it to both Espresso and Compose. Cited at `AccessibilityChecksSamples.kt:88-98`.

## Verification

- [ ] The test runs on real device API 34+. `@SdkSuppress(minSdkVersion = 34)` is present if the module's minSdk is lower.
- [ ] No Robolectric `Log.w` warning "Accessibility checks are currently not supported by Robolectric" appears in test output.
- [ ] The relevant artifact is on `androidTestImplementation`: `androidx.compose.ui:ui-test-junit4-accessibility` (rule path) or `androidx.compose.ui:ui-test-accessibility` + `@OptIn(ExperimentalTestApi::class)` (`ComposeUiTest` path).
- [ ] `enableAccessibilityChecks(...)` is called once per test (or in `@Before`); `disableAccessibilityChecks()` is called only when intentionally suppressing checks.
- [ ] Any `performMultiModalInput { … }` site is followed by an explicit `rule.onRoot().tryPerformAccessibilityChecks()`.
- [ ] Hybrid Compose+View suites obtain the validator via `AccessibilityChecks.enable()` and pass it to `enableAccessibilityChecks(validator)`.
- [ ] No `enableAccessibilityChecks` call is made on a non-`AndroidComposeTestRule` instance.

## References

- `enableAccessibilityChecks` (rule path): `compose/ui/ui-test-junit4-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/junit4/accessibility/AndroidComposeTestRuleExt.android.kt:44-75`
- `ComposeTestRule` overload — NotImplementedError: `compose/ui/ui-test-junit4-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/junit4/accessibility/ComposeTestRuleExt.android.kt:38-66`
- `enableAccessibilityChecks` (ComposeUiTest path): `compose/ui/ui-test-accessibility/src/androidMain/kotlin/androidx/compose/ui/test/accessibility/ComposeUiTestExt.android.kt:44-77`
- Robolectric inconclusive behavior (warns + still installs validator): `ComposeUiTestExt.android.kt:50-61`, `AndroidComposeTestRuleExt.android.kt:50-64`, b/332778271
- Auto-check call sites in `Actions.kt`: `compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/Actions.kt:79, 160, 189, 236, 402, 451, 496, 535, 582 (omitted), 697, 780, 948`
- Samples: `compose/ui/ui-test-accessibility/samples/src/main/java/androidx/compose/ui/test/accessibility/samples/AccessibilityChecksSamples.kt:42-98`
- Espresso accessibility checks: https://developer.android.com/training/testing/espresso/accessibility-checking
- Test for accessibility (Compose): https://developer.android.com/develop/ui/compose/accessibility/testing
- Compose UI testing release notes: https://developer.android.com/jetpack/androidx/releases/compose-ui
<!-- END_FILE path=skydoves/android-testing-skills/compose/debug/enabling-accessibility-checks/SKILL.md -->

<!-- BEGIN_FILE path=skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md -->

## File: `skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md`

Source: https://raw.githubusercontent.com/skydoves/android-testing-skills/main/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md

---
name: capturing-preview-screenshots-in-ci
description: Use this skill to render every Jetpack Compose `@Preview` as a screenshot on a real Android device or emulator and publish a browsable HTML catalog from CI. Covers the Compose HotSwan Gradle compiler plugin (`com.github.skydoves.compose.hotswan.compiler`) and `debugImplementation("com.github.skydoves.compose.hotswan:preview")`, the `captureAllPreviews` task, capturing one preview over ADB via `HotSwanPreviewActivity` + `screencap`, the `hotSwanCompiler { preview { renderDelayMs; demoMode; sdkModeEnabled } }` DSL, per-preview `@PreviewScreenshot(renderDelay = …)`, running it on an emulator in GitHub Actions (`reactivecircus/android-emulator-runner` or Gradle Managed Devices) and deploying the catalog to GitHub Pages, and how device rendering differs from host-JVM tools (Paparazzi, Roborazzi). Use when the user mentions "captureAllPreviews", "HotSwan", "preview screenshots in CI", "screenshot catalog", "preview catalog on GitHub Pages", or "Paparazzi vs Roborazzi vs device screenshots".
license: Apache-2.0. See LICENSE for complete terms.
metadata:
  author: Jaewoong Eum (skydoves)
  keywords:
  - jetpack-compose
  - ui-testing
  - screenshot-testing
  - compose-preview
  - hotswan
  - captureAllPreviews
  - preview-catalog
  - github-actions
  - github-pages
  - paparazzi-roborazzi
---

# Capturing Preview Screenshots In CI — A Device-Rendered Catalog On Every Commit

A `@Preview` lives in one engineer's IDE, behind a recompile, on a renderer (layoutlib) that is not the device. This skill turns it into a shared artifact: render every `@Preview` on a real device/emulator (real ART, real fonts, real image loading, system bars), collect the PNGs into a searchable HTML catalog, regenerate it from CI on every commit, and serve it from GitHub Pages. The tool is Compose HotSwan's Gradle plugin. For structuring previews so this is worth doing, see `../developing-with-compose-previews/SKILL.md`.

## When to use this skill

- The user wants `./gradlew captureAllPreviews` — render all `@Preview`s and produce an HTML catalog.
- The user wants to screenshot one preview from a shell script over ADB without the IDE.
- The user wants a preview catalog deployed to GitHub Pages so designers/QA/PMs can browse components at a URL.
- A preview that loads a network image or settles an animation is captured half-painted — needs render-delay tuning.
- The user asks "Paparazzi vs Roborazzi vs device screenshots — which, and can I run both?".

## When NOT to use this skill

- The user wants pixel-diff golden-image regression gates (store a reference PNG, fail on diff). `captureAllPreviews` does not diff; that is Paparazzi's/Roborazzi's job. Run both if you need both — see the comparison table below.
- The user wants behavioral assertions on a Compose UI (`ComposeTestRule`, finders) — use `../../setup/choosing-test-rule-vs-runtest/SKILL.md` and the `compose/finders/` skills.
- The user is fixing why a preview won't render or keeps going "out of date" — that is preview structure; use `../developing-with-compose-previews/SKILL.md`.
- The user wants Compose live hot reload (edit code, see it on a running device) — that is the HotSwan IDE plugin's reload feature, a different surface from screenshot capture.

## Prerequisites

- A connected device or running emulator with the app installed and **launched at least once** in the current run — `captureAllPreviews` drives the *running* app's process so previews render with the real dependency graph (Hilt/Koin, network, DB) and need no mocks.
- The HotSwan Gradle compiler plugin and the preview library (versions from the project's catalog; `1.3.2` at time of writing):

```kotlin
// libs.versions.toml
[plugins]
hotswan-compiler = { id = "com.github.skydoves.compose.hotswan.compiler", version = "1.3.2" }

// root build.gradle.kts
plugins { alias(libs.plugins.hotswan.compiler) apply false }

// app module build.gradle.kts
plugins { alias(libs.plugins.hotswan.compiler) }
dependencies {
    debugImplementation("com.github.skydoves.compose.hotswan:preview:1.3.2")  // debug only — out of release builds
}
```

- For CI: an emulator step (`reactivecircus/android-emulator-runner@v2`) or Gradle Managed Devices (see `../../../instrumentation/managed-devices/running-tests-on-gradle-managed-devices/SKILL.md`). KVM enabled on the runner for an accelerated emulator.

## Workflow

- [ ] **1. Verify why this needs a device.** Host-JVM renderers (Paparazzi, Roborazzi) run layoutlib without a device — fast, but the pixels are an approximation. Device rendering goes through ART: device font metrics, real Coil/Glide loading (placeholder, network image, crossfade all execute), GPU/AGSL/blur on the real path, and the full screen including status and navigation bars. The cost is an emulator in CI. Accept that trade only if catalog fidelity matters; otherwise stick with host-JVM diffing.

- [ ] **2. Capture one preview over ADB (the primitive).** With the debug app built and launched once on the device, the HotSwan preview library exposes `HotSwanPreviewActivity`, which takes the fully-qualified `@Preview` function name as a `composable` string extra:

```bash
adb shell am start -S \
  -n com.example.app/com.skydoves.compose.hotswan.preview.HotSwanPreviewActivity \
  --es composable "com.example.app.feature.home.PokedexHomePreview"
sleep 1                                  # let it render
adb exec-out screencap -p > home-preview.png
```

  Replace the package with the `applicationId` and the extra with the FQN of the preview function. This is the unit every higher-level capture is built on; doing it preview-by-preview does not scale, so use step 3.

- [ ] **2a. (Optional) interactive loop in the IDE.** With the HotSwan IDE plugin installed, the gutter icon next to a `@Preview` launches it on device in under half a second with no rebuild, and resolves `@PreviewParameter` providers via reflection. The IDE plugin is only needed for that interactive flow and for live hot reload — `captureAllPreviews` below needs only the Gradle plugin.

- [ ] **3. Capture every preview at once.** With the app running on a connected device:

```bash
./gradlew captureAllPreviews
```

  The task: scans every `.kt` under `src/` for `@Preview` functions and resolves each one's FQN and Gradle module; enables Android System UI Demo Mode so the clock/battery/signal are pinned (diffs stay about your UI, not the time of day); for each preview launches `HotSwanPreviewActivity`, waits the render delay, runs `screencap`; restores the status bar and returns the device to the app's main Activity; generates `index.html`. Everything lands in `.hotswan/preview-captures/` at the project root. The catalog has search, module grouping, dark/light toggle, fullscreen view, and per-shot device model + timestamp. With `sdkModeEnabled = true` it also traces each preview to the composable it wraps and renders a KDoc + parameter table (a design-system reference that cannot drift). No test code anywhere — the task reads `@Preview` annotations directly.

- [ ] **4. Tune the render delay: small global default, per-preview overrides.** A shot is taken a fixed number of ms after the composable launches. Too short and a screen loading a network image / running a query / starting an animation is captured half-painted; too long and a big catalog wastes minutes. Set a low global default near the floor and pay extra only where it is earned:

```kotlin
// app module build.gradle.kts
hotSwanCompiler {
    preview {
        renderDelayMs.set(1000L)        // ships at 2500L; most previews are static layout — keep the baseline low
        demoMode.set(true)              // pin status bar for deterministic shots
        sdkModeEnabled.set(false)       // true => KDoc + parameter tables in the catalog (design systems)
    }
}
```

```kotlin
// per-preview override for the slow minority (network/DB/animation): 3000–5000 ms is typical
@Preview
@PreviewScreenshot(renderDelay = 4000)
@Composable
private fun PokemonDetailPreview() { AppTheme { PokemonDetail(pokemon = samplePokemon) } }
```

  A preview with no `@PreviewScreenshot` falls back to the global value, so fast stays fast. If most of your previews are data-loading feature screens, the other valid choice is a higher global and overrides on the static minority — match the baseline to the majority.

- [ ] **5. Run it in GitHub Actions on an emulator.** `captureAllPreviews` is a normal Gradle task driving ADB, so it runs anywhere a managed Android device exists. The app must be installed and launched before the task runs:

```yaml
# .github/workflows/preview-screenshots.yml
name: Preview Screenshots
on:
  workflow_dispatch:
  push: { branches: [ main ], paths: [ '**/*.kt', '**/*.xml' ] }
permissions: { contents: write, pages: write, id-token: write }
concurrency: { group: preview-screenshots, cancel-in-progress: true }

jobs:
  capture:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: zulu, java-version: 17 }
      - name: Enable KVM
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules && sudo udevadm trigger --name-match=kvm
      - run: ./gradlew :app:assembleDebug
      - run: rm -rf .hotswan/preview-captures        # so a deleted preview leaves the catalog
      - name: Run emulator and capture
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 31
          arch: x86_64
          profile: pixel_6
          emulator-options: -no-snapshot-save -no-window -gpu swiftshader_indirect -noaudio -no-boot-anim
          disable-animations: true
          script: |
            adb install -r app/build/outputs/apk/debug/app-debug.apk
            adb shell am start -n com.example.app/.MainActivity
            sleep 10
            ./gradlew :app:captureAllPreviews
      - uses: actions/upload-artifact@v4
        if: always()                                  # keep whatever rendered even if one preview throws
        with: { name: preview-screenshots, path: .hotswan/preview-captures/, retention-days: 30 }
```

  (Gradle Managed Devices is the equivalent if you prefer Google's built-in option — see the GMD skill. The runner action is just less config for a single device.)

- [ ] **6. Deploy the catalog to GitHub Pages.** A zip you download is not a team asset; a URL is. A second job publishes the captured directory:

```yaml
  deploy:
    needs: capture
    runs-on: ubuntu-latest
    environment: { name: github-pages, url: '${{ steps.deployment.outputs.page_url }}' }
    steps:
      - uses: actions/download-artifact@v4
        with: { name: preview-screenshots, path: preview-captures }
      - uses: actions/configure-pages@v5
      - uses: actions/upload-pages-artifact@v3
        with: { path: preview-captures }
      - id: deployment
        uses: actions/deploy-pages@v4
```

  Push to `main` → emulator boots → every `@Preview` is rendered and screenshotted → the HTML catalog is built → Pages serves the new version.

## Patterns

### Pattern: capturing in CI without the app running

```bash
# WRONG — captureAllPreviews on a fresh emulator with nothing installed
- uses: reactivecircus/android-emulator-runner@v2
  with:
    api-level: 31
    script: ./gradlew :app:captureAllPreviews
# WRONG because: HotSwanPreviewActivity renders inside the *running app's* process. With no APK
# installed and no Activity started, every launch fails and the catalog comes out empty.
```

```bash
# RIGHT — build, install, launch, settle, then capture
    script: |
      adb install -r app/build/outputs/apk/debug/app-debug.apk
      adb shell am start -n com.example.app/.MainActivity
      sleep 10
      ./gradlew :app:captureAllPreviews
```

### Pattern: one global render delay set high "to be safe"

```kotlin
// WRONG
hotSwanCompiler { preview { renderDelayMs.set(5000L) } }
// WRONG because: every preview now costs 5 s. A 60-preview catalog wastes ~4 extra minutes per run
// to accommodate the handful that actually load remote data.
```

```kotlin
// RIGHT — low global, opt into the cost where the pixels need it
hotSwanCompiler { preview { renderDelayMs.set(1000L); demoMode.set(true) } }

@Preview @PreviewScreenshot(renderDelay = 4000) @Composable
private fun NetworkImagePreview() { AppTheme { UserAvatar(imageUrl = "https://example.com/p.jpg") } }
```

### Pattern: treating `captureAllPreviews` as a regression gate

```kotlin
// WRONG — expecting captureAllPreviews to fail the build on a visual change
- run: ./gradlew captureAllPreviews   # then... assume it diffs against last run? it does not.
// WRONG because: captureAllPreviews produces a catalog; it does not store golden images or pixel-diff.
// Nothing fails when a screenshot changes.
```

```kotlin
// RIGHT — pick the tool for the job; run both if you need both
// Pixel-diff regression gate, no emulator, fast: Paparazzi or Roborazzi (test class per composable, golden PNGs).
// Browsable device-rendered catalog for docs/design review: captureAllPreviews.
// Many projects run Paparazzi/Roborazzi on PRs as a gate AND captureAllPreviews on main for the catalog.
```

## HotSwan `captureAllPreviews` vs Paparazzi / Roborazzi

| Aspect | `captureAllPreviews` (HotSwan) | Paparazzi / Roborazzi |
|---|---|---|
| Rendering | Real device or emulator (ART) | Host JVM, layoutlib |
| System bars | Included (status + navigation) | Not included |
| Runtime behavior | Full — network, image loading, DB, DI all execute | UI shell only |
| Test code required | None — scans `@Preview` directly | One test class per composable |
| Output | PNGs + searchable HTML catalog (module grouping, KDoc, params) | PNGs |
| Pixel-diff regression | Not built in | Yes — the core feature |
| CI setup | Emulator required (GitHub Actions / GMD supported) | No emulator needed |
| Best for | Visual cataloging, documentation, design review | Golden-image regression testing |

## Mandatory rules

- **MUST** build, install, and launch the debug app on the device/emulator **before** `captureAllPreviews` — it renders in the running app's process.
- **MUST** keep the preview library on `debugImplementation` so `HotSwanPreviewActivity` never ships in release builds.
- **MUST** set a low global `renderDelayMs` and use `@PreviewScreenshot(renderDelay = …)` only on previews that load remote data or settle animations — not a blanket high default.
- **MUST** clear `.hotswan/preview-captures/` before a CI run so deleted previews disappear from the catalog instead of lingering, and use `if: always()` on the artifact upload.
- **MUST NOT** treat `captureAllPreviews` as a pixel-diff regression gate — it has no golden-image comparison. Pair it with Paparazzi/Roborazzi if you need that.
- **MUST NOT** rely on host-JVM screenshot tools (Paparazzi/Roborazzi) when the screenshot must match device fonts, real image loading, GPU/AGSL effects, or system chrome — those need device rendering.
- **PREFERRED:** enable `demoMode` so the status bar is deterministic across shots; enable `sdkModeEnabled` for design-system modules so the catalog carries KDoc + parameter tables.
- **PREFERRED:** deploy the catalog to GitHub Pages so it has a stable URL non-engineers can open.

## Verification

- [ ] `./gradlew captureAllPreviews` with the app running produces `.hotswan/preview-captures/index.html` and one PNG per `@Preview`.
- [ ] The single-preview ADB recipe (`am start … HotSwanPreviewActivity --es composable <FQN>` + `screencap`) returns a non-empty PNG of that composable.
- [ ] `debugImplementation("com.github.skydoves.compose.hotswan:preview:…")` (not `implementation`/`releaseImplementation`); a release build does not contain `HotSwanPreviewActivity`.
- [ ] The CI job installs + launches the app before invoking `captureAllPreviews`; the uploaded artifact is non-empty on a green run.
- [ ] The GitHub Pages deploy job runs `needs: capture` and the published URL shows the latest catalog after a push to `main`.
- [ ] Slow previews (network/DB/animation) carry `@PreviewScreenshot(renderDelay = …)`; the global `renderDelayMs` is near the floor for the static majority.

## References

- hotswan.dev/blog/compose-preview-screenshots-ci — skydoves, "Compose Preview Screenshots in CI: A Real Device Catalog on Every Commit" (single-preview ADB capture, `captureAllPreviews`, render-delay strategy, GitHub Actions + emulator-runner, GitHub Pages deploy, Paparazzi/Roborazzi comparison).
- hotswan.dev/blog/compose-preview-driven-development — skydoves, "Compose Preview Driven Development with Instant Feedback" (Preview Runner, `captureAllPreviews`, why device rendering, CI workflow).
- github.com/skydoves/compose-hotswan — the HotSwan Gradle compiler plugin (`com.github.skydoves.compose.hotswan.compiler`), the `preview` artifact, `HotSwanPreviewActivity`, the `captureAllPreviews` task, and the `hotSwanCompiler { preview { … } }` / `@PreviewScreenshot` API.
- github.com/skydoves/pokedex-compose — a reference project running this exact setup (the `screenshot.yml` workflow and the published preview catalog).
- developer.android.com/develop/ui/compose/tooling/previews — `@Preview` and `@PreviewParameter` (the annotations `captureAllPreviews` scans).
- github.com/ReactiveCircus/android-emulator-runner — the GitHub Actions emulator step used to host a real Android image in CI.
- Sibling skill: `../developing-with-compose-previews/SKILL.md` — structuring `@Preview` functions so capturing them is worthwhile (state hoisting, `@PreviewParameter`, anti-patterns).
- Cross-set: `../../../instrumentation/managed-devices/running-tests-on-gradle-managed-devices/SKILL.md` — the Gradle Managed Devices alternative to `android-emulator-runner` for hosting the device in CI.
<!-- END_FILE path=skydoves/android-testing-skills/compose/preview/capturing-preview-screenshots-in-ci/SKILL.md -->

<!-- BEGIN_FILE path=android/skills/LICENSE.txt -->

## File: `android/skills/LICENSE.txt`

Source: https://raw.githubusercontent.com/android/skills/main/LICENSE.txt


                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship. For the purposes
      of this License, Derivative Works shall not include works that remain
      separable from, or merely link (or bind by name) to the interfaces of,
      the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this definition, "submitted"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated within the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or contributory patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          as part of the Derivative Works; within the Source form or
          documentation, if provided along with the Derivative Works; or,
          within a display generated by the Derivative Works, if and
          wherever such third-party notices normally appear. The contents
          of the NOTICE file are for informational purposes only and
          do not modify the License. You may add Your own attribution
          notices within Derivative Works that You distribute, alongside
          or as an addendum to the NOTICE text from the Work, provided
          that such additional attribution notices cannot be construed
          as modifying the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different license terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.
      Notwithstanding the above, nothing herein shall supersede or modify
      the terms of any separate license agreement you may have executed
      with Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor,
      except as required for reasonable and customary use in describing the
      origin of the Work and reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Additional Liability. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations and/or rights consistent with this
      License. However, in accepting such obligations, You may act only
      on Your own behalf and on Your sole responsibility, not on behalf
      of any other Contributor, and only if You agree to indemnify,
      defend, and hold each Contributor harmless for any liability
      incurred by, or claims asserted against, such Contributor by reason
      of your accepting any such warranty or additional liability.

   END OF TERMS AND CONDITIONS

   APPENDIX: How to apply the Apache License to your work.

      To apply the Apache License to your work, attach the following
      boilerplate notice, with the fields enclosed by brackets "[]"
      replaced with your own identifying information. (Don't include
      the brackets!)  The text should be enclosed in the appropriate
      comment syntax for the file format. We also recommend that a
      file or class name and description of purpose be included on the
      same "printed page" as the copyright notice for easier
      identification within third-party archives.

   Copyright [yyyy] [name of copyright owner]

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
<!-- END_FILE path=android/skills/LICENSE.txt -->

<!-- BEGIN_FILE path=chrisbanes/skills/LICENSE -->

## File: `chrisbanes/skills/LICENSE`

Source: https://raw.githubusercontent.com/chrisbanes/skills/main/LICENSE

                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship. For the purposes
      of this License, Derivative Works shall not include works that remain
      separable from, or merely link (or bind by name) to the interfaces of,
      the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this definition, "submitted"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated within the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or contributory patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          as part of the Derivative Works; within the Source form or
          documentation, if provided along with the Derivative Works; or,
          within a display generated by the Derivative Works, if and
          wherever such third-party notices normally appear. The contents
          of the NOTICE file are for informational purposes only and
          do not modify the License. You may add Your own attribution
          notices within Derivative Works that You distribute, alongside
          or as an addendum to the NOTICE text from the Work, provided
          that such additional attribution notices cannot be construed
          as modifying the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different license terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.
      Notwithstanding the above, nothing herein shall supersede or modify
      the terms of any separate license agreement you may have executed
      with Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor,
      except as required for reasonable and customary use in describing the
      origin of the Work and reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Additional Liability. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations and/or rights consistent with this
      License. However, in accepting such obligations, You may act only
      on Your own behalf and on Your sole responsibility, not on behalf
      of any other Contributor, and only if You agree to indemnify,
      defend, and hold each Contributor harmless for any liability
      incurred by, or claims asserted against, such Contributor by reason
      of your accepting any such warranty or additional liability.

   END OF TERMS AND CONDITIONS

   APPENDIX: How to apply the Apache License to your work.

      To apply the Apache License to your work, attach the following
      boilerplate notice, with the fields enclosed by brackets "[]"
      replaced with your own identifying information. (Don't include
      the brackets!)  The text should be enclosed in the appropriate
      comment syntax for the file format. We also recommend that a
      file or class name and description of purpose be included on the
      same "printed page" as the copyright notice for easier
      identification within third-party archives.

   Copyright [yyyy] [name of copyright owner]

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
<!-- END_FILE path=chrisbanes/skills/LICENSE -->

<!-- BEGIN_FILE path=liuyi0808/android-review/LICENSE -->

## File: `liuyi0808/android-review/LICENSE`

Source: https://raw.githubusercontent.com/liuyi0808/android-review/main/LICENSE

MIT License

Copyright (c) 2026 liuyi

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
<!-- END_FILE path=liuyi0808/android-review/LICENSE -->

<!-- BEGIN_FILE path=skydoves/android-testing-skills/LICENSE -->

## File: `skydoves/android-testing-skills/LICENSE`

Source: https://raw.githubusercontent.com/skydoves/android-testing-skills/main/LICENSE

                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship. For the purposes
      of this License, Derivative Works shall not include works that remain
      separable from, or merely link (or bind by name) to the interfaces of,
      the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this definition, "submitted"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated within the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or contributory patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          as part of the Derivative Works; within the Source form or
          documentation, if provided along with the Derivative Works; or,
          within a display generated by the Derivative Works, if and
          wherever such third-party notices normally appear. The contents
          of the NOTICE file are for informational purposes only and
          do not modify the License. You may add Your own attribution
          notices within Derivative Works that You distribute, alongside
          or as an addendum to the NOTICE text from the Work, provided
          that such additional attribution notices cannot be construed
          as modifying the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different license terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.
      Notwithstanding the above, nothing herein shall supersede or modify
      the terms of any separate license agreement you may have executed
      with Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor,
      except as required for describing the origin of the Work and
      reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Support. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations and/or rights consistent with this
      License. However, in accepting such obligations, You may act only
      on Your own behalf and on Your sole responsibility, not on behalf
      of any other Contributor, and only if You agree to indemnify,
      defend, and hold each Contributor harmless for any liability
      incurred by, or claims asserted against, such Contributor by reason
      of your accepting any such warranty or support.

   END OF TERMS AND CONDITIONS

   APPENDIX: How to apply the Apache License to your work.

      To apply the Apache License to your work, attach the following
      boilerplate notice, with the fields enclosed by brackets "[]"
      replaced with your own identifying information. (Don't include
      the brackets!)  The text should be enclosed in the appropriate
      comment syntax for the file format. We also recommend that a
      file or class name and description of purpose be included on the
      same "printed page" as the copyright notice for easier
      identification within third-party archives.

   Copyright 2026 Jaewoong Eum (skydoves)

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
<!-- END_FILE path=skydoves/android-testing-skills/LICENSE -->
