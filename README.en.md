# Timpact

**The impact of your time**

Timpact is a Windows desktop app that turns the price of what you want to buy into the hours and minutes of work it takes to pay for it. With that number in front of you, you can decide calmly: buy it, put it on your wishlist for 72 hours, or discard it and get that time back. No accounts, no internet connection, and your data never leaves your computer.

Version 1.0.0 · Created by Irene Guerrero Recio · [Download the latest release](https://github.com/ireguerrr/Timpact/releases/latest) · Contact: [LinkedIn](https://www.linkedin.com/in/ireneguerr)

[Versión en español](README.md)

> The app's interface is in Spanish. Throughout this README, on-screen labels are shown in Spanish with an English translation.

---

## Contents

1. [What it is and what problem it solves](#what-it-is-and-what-problem-it-solves)
2. [Download and installation](#download-and-installation)
3. [Features](#features)
4. [How it was designed](#how-it-was-designed)
5. [Testing and improvements](#testing-and-improvements)
6. [How the calculation works](#how-the-calculation-works)
7. [Key decisions](#key-decisions)
8. [Privacy](#privacy)
9. [Quality and accessibility](#quality-and-accessibility)
10. [Tech stack and build](#tech-stack-and-build)
11. [Limitations](#limitations)
12. [What's next](#whats-next)
13. [License](#license)

Architecture, Maven, building the executable, the visual system and every decision with the alternative that was discarded are covered in the **[technical documentation](Technical_documentation.md)**.

---

## What it is and what problem it solves

We judge a price in euros against other prices, not against the time we spend earning it: €90 can feel cheap or expensive depending on the day. Paying by card makes it even more abstract, because you never see the money leave. Timpact converts it into a unit everyone can feel, hours of work: using your net salary and working hours, it works out what one hour of your time is worth and, from there, how much work each purchase costs you.

It doesn't forbid anything or tell you off: it helps you stop and think. If you're not sure, you leave it on your wishlist for 72 hours; if you discard it, those hours are added to your recovered time. It's for anyone who earns a salary and wants to spend more mindfully, without spreadsheets.

## Download and installation

**Requirements:** 64-bit Windows 10 or 11. No need to install Java: Timpact ships with its own.

The [Releases](https://github.com/ireguerrr/Timpact/releases/latest) page has two zip files:

| Zip | For | Contents |
|---|---|---|
| `Timpact-1.0.0-windows.zip` | Using the app | The `Timpact-1.0.0` folder with `Timpact.exe`, `app\` (the program) and `runtime\` (the Java runtime the app uses). |
| `Timpact-1.0.0-codigo.zip` | Reading or building the code | The full project, same as this repository. |

To use it:

1. Download `Timpact-1.0.0-windows.zip`.
2. Unzip it anywhere, for example in `Documents`. This creates the `Timpact-1.0.0` folder.
3. Open `Timpact.exe` inside that folder. Don't move it out: it needs the `app` and `runtime` folders next to it.

**If Windows shows "Windows protected your PC" (SmartScreen):** click **More info** and then **Run anyway**. It appears because the executable isn't digitally signed.

**To uninstall:** delete the `Timpact-1.0.0` folder. To also delete your data and preferences, see [Privacy](#privacy).

### Getting started

1. **Create your profile.** The first time you open Timpact, it opens **Perfil** (Profile): enter your monthly net income and working hours, then click **Guardar perfil** (Save profile). You'll see what your hour is worth.
2. **Calculate.** In **Calculadora** (Calculator), enter what you want to buy and its price, then click **Calcular** (Calculate).
3. **Decide.** **Lo compro** (I'll buy it) saves it in Purchases; **Añadir a la lista de deseos** (Add to wishlist) keeps it in Wishlist for 72 hours so you can think it over; **Descartar** (Discard) adds that time to your recovered hours.
4. **Check your statistics.** Once you've made a few decisions, **Estadísticas** (Statistics) shows where your hours go and how much time you've recovered.

## Features

| Screen | What you can do |
|---|---|
| **Calculadora** (Calculator) | Enter what you want and its price, and see how much work it costs ("10 h 23 min"), with an everyday comparison. |
| **Compras** (Purchases) | History with search (accent- and case-insensitive), filters and editing. Between 7 and 30 days after a purchase, it asks whether you'd buy it again. |
| **Deseos** (Wishlist) | Each wish with its 72-hour pause and countdown. It's a suggestion, not a lock. |
| **Estadísticas** (Statistics) | Where your hours go, how much time you've recovered and what you learn from your purchases. |
| **Perfil** (Profile) | Your income and working hours, your hourly value with its formula, backup and data deletion. |

Also: light, dark or Windows theme, CSV export (opens directly in Excel), custom categories and reasons, Windows notifications when a pause ends, and keyboard shortcuts (Ctrl+N, Ctrl+F, Enter, Delete, Esc).

## How it was designed

### Problem and references

| Reference | What it brings to Timpact |
|---|---|
| Prelec and Simester (2001) | Paying by card makes people spend more: a price shown only in euros barely registers. |
| Thoreau, *Walden* (1854) | The cost of a thing is the amount of life you exchange for it. |
| Robin and Dominguez, *Your Money or Your Life* (1992) | Life energy: money as the hours of life you trade for it. |

This leads to the core idea: show the price in the unit you actually feel, your hours of work, at the moment you decide.

### What already exists

| App | What it does | What Timpact adds |
|---|---|---|
| Monefy | Tracks income and expenses in money, by category. | Spending is measured in hours of work, not euros. |
| Time Is Money | Browser extension that converts prices on websites into hours of work. | Starts from your monthly net salary and working hours, and goes beyond the number: it leads to a decision. |
| Worth My Time Calculator | Calculates how many hours and days of work a price costs. | What happens after you see the number: the 72-hour pause, recovered hours and what you learn from your purchases. |

### Hypothesis and scope

I wanted to test whether seeing how much work something costs right before buying it, with the option to postpone the decision, helps you buy more calmly. And whether that can be done without the app nagging or monitoring you.

**What's in and what's out:**

- **A single profile.** One person, one salary, one work schedule. Multiple profiles would complicate the calculation and aren't needed to test the idea.
- **Everything stays on your computer.** Data is stored locally, with no accounts and no internet. If the app asks for your salary, it has to be able to honestly tell you it never leaves your machine.
- **A pause that suggests, not forces.** If it blocked the purchase, the app would become an obstacle and you'd stop using it.
- **No points or streaks.** Just a few one-time messages when you recover your first day, week or month of work. Streaks make you feel guilty when they break.

Use case, entity-relationship, class and architecture diagrams are in [`docs/Diagramas/`](docs/Diagramas/).

## Testing and improvements

Timpact started as my final project for the Multiplatform Application Development (DAM) vocational degree. At that stage, three kinds of testing were done:

- **Automated tests** with JUnit covering the business rules.
- **37 black-box test cases** run on the executable on Windows 11.
- **A usability test**, from 13 to 21 November 2026: five people from my circle, some with programming experience, used the executable on their own computers. Usage was unguided, with no tasks or script, and they sent their feedback afterwards. It was a qualitative test: no times were measured.

**What came out of it.** They found it "quite intuitive and simple". Nobody found functional bugs: feedback was about presentation, convenience, large screens and code quality. The most repeated request was to also see the money in euros.

Before the final submission, only bugs and anything that could cause data loss were fixed; the improvements were left as proposals. **Version 1.0.0 is the release that delivers them:**

| Proposed | In 1.0.0 |
|---|---|
| Show spending in euros next to hours | Purchases shows total hours and euros. |
| Follow the Windows theme | Automatic theme that follows Windows. |
| Large screens and Windows scaling | Text grows with the window; tested from 911 × 485 (laptop at 150%) to 2560 × 1440. |
| Notify when a pause ends | Windows notification. |
| Backup from inside the app | Profile → **Exportar copia de seguridad…** (Export backup…) |
| More readable chart | Up to 6 slices; the rest grouped under "Otras" (Other). |

## How the calculation works

| Rule | Formula |
|---|---|
| Hourly value | monthly net income ÷ (weekly hours × 4.33) |
| Work time | price ÷ hourly value × 60, rounded to the minute, minimum 1 minute |
| Reflection pause | 72 hours from when you add the wish |

A month is counted as 4.33 weeks (52 weeks ÷ 12 months).

**Example.** With €1,500 net per month and 40 hours a week, your hour is worth 1,500 ÷ (40 × 4.33) = **€8.66**. Headphones at €89.99 cost 89.99 ÷ 8.66 × 60 = 623 minutes: **10 h 23 min of work**, about 1.3 days if you work 8 hours a day. A €3 coffee is 21 minutes.

Good to know:

- Each purchase stores your hourly value from the day you recorded it. If you change your profile, existing purchases aren't recalculated.
- If you receive extra payments (in Spain, many salaries are paid in 14 instalments), enter your **annual net income divided by 12** (for example, 14 payments of €1,500 = 21,000 ÷ 12 = €1,750).
- Holidays aren't taken into account: the result is an estimate.
- Amounts can use a comma or a dot as the decimal separator, with at most 2 decimals and no thousands separators (`1500`, `49,99`, `49.99`).

The business rules (RN-01 to RN-10) and each field's limits are in the [technical documentation](Technical_documentation.md#business-rules).

## Key decisions

| Decision | Why |
|---|---|
| The big number is work time; euros stay in the background. | Hours are the unit everyone can feel. |
| The 72-hour pause can be skipped: the app asks, but lets you. | A hard lock turns the app into an obstacle, and people abandon it. |
| No points, streaks or badges. | Streaks create guilt when they break. |
| Only "Discard" adds recovered hours; "Delete" doesn't. | If deleting counted, recovered hours would no longer be reliable. |
| All options in a decision carry the same visual weight. | The decision belongs to the person: persuasion lives in the information, not the design. |
| One color, one meaning: blue for brand, orange for spending, violet for wishes, green for recovered time, red for delete. | Color becomes learnable, and there's always text saying the same thing. |

On the technical side: MVC + DAO with SQL only in the DAOs, a `Launcher` class that avoids the JavaFX module error, a reproducible build (same `.jar`, same SHA-256), and a versioned database schema with an automatic backup before upgrading.

Every decision, with the alternative that was discarded, is in the technical documentation: [product](Technical_documentation.md#product-decisions) and [technical](Technical_documentation.md#technical-decisions).

## Privacy

Timpact has no accounts and sends nothing anywhere. You can check it yourself: searching for `java.net`, `HttpClient` or `Socket` in `src/main` returns nothing.

It only stores data on your computer: the database in `%USERPROFILE%\.timpact`, preferences in the Windows registry, and native libraries in temporary folders.

**To delete your data:** Profile → **Borrar todos mis datos…** (Delete all my data…). To uninstall completely, also delete `%USERPROFILE%\.timpact` and remove the preferences with `reg delete "HKCU\Software\JavaSoft\Prefs\com\timpact" /f`.

Details on what it writes, where, and how to verify it are in the [technical documentation](Technical_documentation.md#privacy-verified).

## Quality and accessibility

`.\mvnw clean verify` passes **340 unit tests and 124 UI tests**, with no compiler warnings. Coverage (JaCoCo): 89.9% of lines, 79.9% of branches, 94.4% of methods.

- All tests use a temporary database: they never touch real data.
- WCAG 2.1 AA contrast in both themes, checked on every build.
- Keyboard use verified; text never smaller than 13 px.
- **Not tested:** screen readers (Narrator, NVDA) and Windows high-contrast mode.

## Tech stack and build

Java 21 · JavaFX 21 (FXML and CSS) · SQLite · Maven Wrapper · JUnit 5 · TestFX and Monocle · JaCoCo · jpackage.

On Windows with JDK 21, from the project folder (no need to install Maven):

```powershell
.\mvnw clean verify    # builds and runs all tests
.\mvnw javafx:run      # launches the app
```

Maven from scratch, how to build the `.exe` and what each folder contains are in the [technical documentation](Technical_documentation.md).

## Limitations

- Windows only, Spanish only.
- A single work profile and no sync: data lives in a local file, by design.
- The executable isn't digitally signed: SmartScreen warns you the first time.
- A discarded wish can't be edited or undone.

The full list and known technical debt are in the [technical documentation](Technical_documentation.md#known-limitations).

## What's next

Timpact started as a desktop app, but purchase decisions usually happen with a phone in hand. That's why I'd like to bring it to mobile in the future.

## License

All rights reserved © 2026 Irene Guerrero Recio. You're free to use Timpact; to reuse or redistribute the code, please contact the author. The full text is in [LICENSE](LICENSE), and third-party components and their licenses are in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
