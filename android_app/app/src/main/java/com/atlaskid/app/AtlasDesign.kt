package com.atlaskid.app

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Shared child-facing color tokens; system dark mode selects the alternate scheme. */
object AtlasDesign {
 val violet=Color(0xFF7055C4);val ink=Color(0xFF24203C);val cream=Color(0xFFFAF8FF)
 val light=lightColorScheme(primary=violet,onPrimary=Color.White,background=cream,onBackground=ink,surface=Color.White,onSurface=ink,primaryContainer=Color(0xFFEAE3FF),onPrimaryContainer=Color(0xFF2B175F))
 val dark=darkColorScheme(primary=Color(0xFFC8B9FF),onPrimary=Color(0xFF36216D),background=Color(0xFF161322),onBackground=Color(0xFFF2ECFF),surface=Color(0xFF242034),onSurface=Color(0xFFF2ECFF),primaryContainer=Color(0xFF49367E),onPrimaryContainer=Color(0xFFE9DDFF))
}
