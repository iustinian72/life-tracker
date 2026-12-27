package com.lifetracker.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.lifetracker.app.R

/** One launcher icon. Written by tools/icons.mjs, so change it there. */
class Ico(val alias: String, val design: String, val look: String, @DrawableRes val art: Int, val bg: Color)
val ICONS = listOf(
    Ico(".MainActivity", "Pulse", "Spectrum", R.drawable.i_pulse_rainbow, Color(0xFF101014)),
    Ico(".icon.PulseMonochrome", "Pulse", "Monochrome", R.drawable.i_pulse_mono, Color(0xFFFFFFFF)),
    Ico(".icon.PulseAccent", "Pulse", "Accent", R.drawable.i_pulse_accent, Color(0xFF16240B)),
    Ico(".icon.PulseDuotone", "Pulse", "Duotone", R.drawable.i_pulse_duo, Color(0xFF3A0F2B)),
    Ico(".icon.LinesSpectrum", "Lines", "Spectrum", R.drawable.i_lines_rainbow, Color(0xFF14161A)),
    Ico(".icon.LinesMonochrome", "Lines", "Monochrome", R.drawable.i_lines_mono, Color(0xFFF3F2ED)),
    Ico(".icon.LinesAccent", "Lines", "Accent", R.drawable.i_lines_accent, Color(0xFF0B8A4D)),
    Ico(".icon.LinesDuotone", "Lines", "Duotone", R.drawable.i_lines_duo, Color(0xFF2B1B3D)),
    Ico(".icon.RingsSpectrum", "Rings", "Spectrum", R.drawable.i_rings_rainbow, Color(0xFFFFFFFF)),
    Ico(".icon.RingsMonochrome", "Rings", "Monochrome", R.drawable.i_rings_mono, Color(0xFF000000)),
    Ico(".icon.RingsAccent", "Rings", "Accent", R.drawable.i_rings_accent, Color(0xFFEBE1FD)),
    Ico(".icon.RingsDuotone", "Rings", "Duotone", R.drawable.i_rings_duo, Color(0xFF0C2B33)),
    Ico(".icon.OrbitSpectrum", "Orbit", "Spectrum", R.drawable.i_orbit_rainbow, Color(0xFF0B1030)),
    Ico(".icon.OrbitMonochrome", "Orbit", "Monochrome", R.drawable.i_orbit_mono, Color(0xFF3A3D42)),
    Ico(".icon.OrbitAccent", "Orbit", "Accent", R.drawable.i_orbit_accent, Color(0xFF062A4A)),
    Ico(".icon.OrbitDuotone", "Orbit", "Duotone", R.drawable.i_orbit_duo, Color(0xFFFFF1E8)),
    Ico(".icon.BarsSpectrum", "Bars", "Spectrum", R.drawable.i_bars_rainbow, Color(0xFFFFF6E4)),
    Ico(".icon.BarsMonochrome", "Bars", "Monochrome", R.drawable.i_bars_mono, Color(0xFF1B1B1D)),
    Ico(".icon.BarsAccent", "Bars", "Accent", R.drawable.i_bars_accent, Color(0xFFDE3B45)),
    Ico(".icon.BarsDuotone", "Bars", "Duotone", R.drawable.i_bars_duo, Color(0xFFE3ECFF)),
    Ico(".icon.GridSpectrum", "Grid", "Spectrum", R.drawable.i_grid_rainbow, Color(0xFF1B1F2A)),
    Ico(".icon.GridMonochrome", "Grid", "Monochrome", R.drawable.i_grid_mono, Color(0xFFECEBE7)),
    Ico(".icon.GridAccent", "Grid", "Accent", R.drawable.i_grid_accent, Color(0xFFFFEFDB)),
    Ico(".icon.GridDuotone", "Grid", "Duotone", R.drawable.i_grid_duo, Color(0xFF22183F)),
    Ico(".icon.SeedsSpectrum", "Seeds", "Spectrum", R.drawable.i_seeds_rainbow, Color(0xFFFFFFFF)),
    Ico(".icon.SeedsMonochrome", "Seeds", "Monochrome", R.drawable.i_seeds_mono, Color(0xFF2A2A2C)),
    Ico(".icon.SeedsAccent", "Seeds", "Accent", R.drawable.i_seeds_accent, Color(0xFFD62E8D)),
    Ico(".icon.SeedsDuotone", "Seeds", "Duotone", R.drawable.i_seeds_duo, Color(0xFFFBF0DC)),
)
