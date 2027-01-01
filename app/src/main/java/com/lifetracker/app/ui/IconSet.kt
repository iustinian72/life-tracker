package com.lifetracker.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.lifetracker.app.R

/** One launcher icon. The first is the app's own, drawn by tools/moonicon.py; the others came from tools/icons.mjs. */
class Ico(val alias: String, val design: String, val look: String, @DrawableRes val art: Int, val bg: Color)
val ICONS = listOf(
    Ico(".MainActivity", "Life Tracker", "On the Moon", R.drawable.i_moon, Old.c0B0E18),
    Ico(".icon.PulseFirst", "Pulse", "Spectrum", R.drawable.i_pulse_rainbow, Old.c101014),
    Ico(".icon.PulseMonochrome", "Pulse", "Monochrome", R.drawable.i_pulse_mono, Old.cFFFFFF),
    Ico(".icon.PulseAccent", "Pulse", "Accent", R.drawable.i_pulse_accent, Old.c16240B),
    Ico(".icon.PulseDuotone", "Pulse", "Duotone", R.drawable.i_pulse_duo, Old.c3A0F2B),
    Ico(".icon.LinesSpectrum", "Lines", "Spectrum", R.drawable.i_lines_rainbow, Old.c14161A),
    Ico(".icon.LinesMonochrome", "Lines", "Monochrome", R.drawable.i_lines_mono, Old.cF3F2ED),
    Ico(".icon.LinesAccent", "Lines", "Accent", R.drawable.i_lines_accent, Old.c0B8A4D),
    Ico(".icon.LinesDuotone", "Lines", "Duotone", R.drawable.i_lines_duo, Old.c2B1B3D),
    Ico(".icon.RingsSpectrum", "Rings", "Spectrum", R.drawable.i_rings_rainbow, Old.cFFFFFF),
    Ico(".icon.RingsMonochrome", "Rings", "Monochrome", R.drawable.i_rings_mono, Old.c000000),
    Ico(".icon.RingsAccent", "Rings", "Accent", R.drawable.i_rings_accent, Old.cEBE1FD),
    Ico(".icon.RingsDuotone", "Rings", "Duotone", R.drawable.i_rings_duo, Old.c0C2B33),
    Ico(".icon.OrbitSpectrum", "Orbit", "Spectrum", R.drawable.i_orbit_rainbow, Old.c0B1030),
    Ico(".icon.OrbitMonochrome", "Orbit", "Monochrome", R.drawable.i_orbit_mono, Old.c3A3D42),
    Ico(".icon.OrbitAccent", "Orbit", "Accent", R.drawable.i_orbit_accent, Old.c062A4A),
    Ico(".icon.OrbitDuotone", "Orbit", "Duotone", R.drawable.i_orbit_duo, Old.cFFF1E8),
    Ico(".icon.BarsSpectrum", "Bars", "Spectrum", R.drawable.i_bars_rainbow, Old.cFFF6E4),
    Ico(".icon.BarsMonochrome", "Bars", "Monochrome", R.drawable.i_bars_mono, Old.c1B1B1D),
    Ico(".icon.BarsAccent", "Bars", "Accent", R.drawable.i_bars_accent, Old.cDE3B45),
    Ico(".icon.BarsDuotone", "Bars", "Duotone", R.drawable.i_bars_duo, Old.cE3ECFF),
    Ico(".icon.GridSpectrum", "Grid", "Spectrum", R.drawable.i_grid_rainbow, Old.c1B1F2A),
    Ico(".icon.GridMonochrome", "Grid", "Monochrome", R.drawable.i_grid_mono, Old.cECEBE7),
    Ico(".icon.GridAccent", "Grid", "Accent", R.drawable.i_grid_accent, Old.cFFEFDB),
    Ico(".icon.GridDuotone", "Grid", "Duotone", R.drawable.i_grid_duo, Old.c22183F),
    Ico(".icon.SeedsSpectrum", "Seeds", "Spectrum", R.drawable.i_seeds_rainbow, Old.cFFFFFF),
    Ico(".icon.SeedsMonochrome", "Seeds", "Monochrome", R.drawable.i_seeds_mono, Old.c2A2A2C),
    Ico(".icon.SeedsAccent", "Seeds", "Accent", R.drawable.i_seeds_accent, Old.cD62E8D),
    Ico(".icon.SeedsDuotone", "Seeds", "Duotone", R.drawable.i_seeds_duo, Old.cFBF0DC),
)
