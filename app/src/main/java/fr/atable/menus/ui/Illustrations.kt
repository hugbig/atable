package fr.atable.menus.ui

import androidx.annotation.DrawableRes
import fr.atable.menus.R
import fr.atable.menus.domain.Slot

/** The image for a meal. Every family gets its own illustration in a later milestone. */
@Suppress("UNUSED_PARAMETER")
@DrawableRes
fun illustrationFor(family: String?, slot: Slot): Int = R.drawable.ill_placeholder
