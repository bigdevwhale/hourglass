<p align="center"><img src="docs/icon-512.png" width="128" alt=""></p>

<h1 align="center">Hourglass</h1>

<p align="center">How long statistics give you, and how many years your choices can win back.<br>
<a href="https://bigdevwhale.github.io/stillcraft/apps/hourglass/">Website</a> · <a href="https://github.com/bigdevwhale/hourglass/releases/latest/download/Hourglass.apk">Download APK</a> · <a href="README.ru.md">Русский</a></p>

Answer a few questions: sex, age, country and how you live. The app counts how long people like you live on average. Then you can live that life again, chapter by chapter, choosing as you go, and see at the end how long you lasted.

Your life is a brass hourglass. The sand above is the years the forecast still gives you, and it grows or shrinks with every choice. Below, the lived years settle in coloured layers: golden for healthy years, ashen for risky ones, rosy for happy ones. No two lives look alike.

<p align="center">
<img src="docs/screenshots/en/1-home.png" width="200" alt="Home">
<img src="docs/screenshots/en/2-forecast.png" width="200" alt="Forecast">
<img src="docs/screenshots/en/3-chapter.png" width="200" alt="A chapter">
<img src="docs/screenshots/en/4-end.png" width="200" alt="The end">
</p>

## What's inside

- **An honest forecast.** Mortality rises with age by Gompertz's law. The model is fitted to the average lifespan of each of 66 countries, and every habit multiplies the risk by a figure from large studies. You see the expected age, the range for 8 in 10 such people and what each answer adds or takes away.
- **Food as a checklist.** Tick what you usually eat: vegetables, fish, sausages, fast food, sweets. The diet level is worked out for you.
- **«What if…».** Change habits on the forecast screen and watch the number move.
- **A life in chapters.** Every five years brings one of 45 events: a friend asking you to run, a promotion with late nights, a puppy at the door, a dream motorbike, retirement, grandchildren, illnesses. Each choice changes your years and your joy, and the card's back says what science knows about it.
- **Willpower.** A step towards health costs will; a step back is free. The body catches up slowly: after quitting smoking the risk falls over about ten years.
- **The twin.** A copy of you lives your starting life unchanged, under the same fate. When the twin dies, you learn of it. The only difference between you is your choices.
- **Fate is real.** Every year is an honest roll, so a life can end early. «Same fate, other choices» replays it with the very same rolls.
- **Ready lives and the life of the day.** Seven characters from Russia, Japan, the US, Germany, Kazakhstan, Italy and Nigeria. Every day there is one new life, the same for everyone.
- **A shelf of hourglasses and 14 medals.** «A hundred», «Beat the twin», «Blue zone», «Underdog», «Short but bright» and more.
- Settings hold the language, how fast the years go and links to the author.
- No account, no internet. English and Russian.

<p align="center">
<img src="docs/screenshots/en/5-food.png" width="200" alt="Food">
<img src="docs/screenshots/en/6-choice.png" width="200" alt="A choice">
<img src="docs/screenshots/en/7-shelf.png" width="200" alt="Shelf">
<img src="docs/screenshots/en/8-medals.png" width="200" alt="Medals">
</p>

This is a game on average figures, not a medical forecast.

## Build

Android Studio or `./gradlew assembleDebug` (JDK 17+). `-Pdemo` builds `app.hourglass.demo` with a filled shelf; `./gradlew testDebugUnitTest -Prender --tests '*RenderScreens*'` draws the screens to `app/build/art`. The art is made with Codex (`tools/gen_art.py`) and packed by `tools/pack_art.py`.
