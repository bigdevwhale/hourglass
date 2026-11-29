package app.hourglass.data

import app.hourglass.domain.Life
import app.hourglass.domain.Presets
import app.hourglass.domain.Setup

/** For screenshots (`-Pdemo`): your answers, a shelf of finished lives and one life in progress. */
object Demo {
    fun seedIfEmpty(store: Store) {
        if (store.me != null || store.shelf.isNotEmpty()) return
        val me = Setup(false, 34, "RU", intArrayOf(3, 2, 1, 1, 2, 1, 1, 0, 1))
        store.me = me
        val lives = listOf(
            me to 11L, Presets.all[1].setup to 12L, Presets.all[0].setup to 13L, Presets.all[5].setup to 14L,
            me to 15L, Presets.all[3].setup to 16L, Presets.all[4].setup to 17L, me to 18L,
        )
        for ((s, seed) in lives) store.close(play(Life(seed, s).begin(), seed))
        // a life in the middle, with the choice of the chapter waiting
        val l = Life(21L, me).begin()
        val r = java.util.Random(21)
        while (l.age < 47 && !l.dead) {
            if (!l.canLive) l.choose(goodChoice(l, r))
            l.year()
            if (!l.dead && l.chapterLeft <= 0) l.startChapter()
        }
        store.life = l
        store.touch()
    }

    /** Plays to the end, leaning towards healthy choices. */
    private fun play(l: Life, seed: Long): Life {
        val r = java.util.Random(seed)
        while (!l.dead) {
            if (!l.canLive) l.choose(goodChoice(l, r))
            l.year()
            if (!l.dead && l.chapterLeft <= 0) l.startChapter()
        }
        return l
    }

    private fun goodChoice(l: Life, r: java.util.Random): Int {
        val ch = l.choices()
        val ok = ch.indices.filter { ch[it].wp <= l.wp }
        return if (ok.isEmpty()) ch.indices.first { ch[it].wp == 0 } else if (r.nextDouble() < 0.7) ok.first() else ok[r.nextInt(ok.size)]
    }
}
