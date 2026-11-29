package com.atlaskid.app

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Shared child-facing color tokens; system dark mode selects the alternate scheme. */
object AtlasDesign {
 val violet=Color(0xFF635BFF);val ink=Color(0xFF10142C);val cream=Color(0xFFF3F5FB)
 val light=lightColorScheme(primary=violet,onPrimary=Color.White,background=cream,onBackground=ink,surface=Color.White,onSurface=ink,primaryContainer=Color(0xFFDCEBFF),onPrimaryContainer=Color(0xFF101A5A))
 val dark=darkColorScheme(primary=Color(0xFFC8B9FF),onPrimary=Color(0xFF36216D),background=Color(0xFF10142C),onBackground=Color(0xFFF2ECFF),surface=Color(0xFF1B2442),onSurface=Color(0xFFF2ECFF),primaryContainer=Color(0xFF293A75),onPrimaryContainer=Color(0xFFE9DDFF))
}
