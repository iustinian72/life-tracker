package com.lifetracker.app.ui

import androidx.compose.ui.graphics.Color
import com.lifetracker.app.os.*
import lifetrackerios.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource

/** One launcher icon. Same as on Android. */
class Ico(val alias: String, val design: String, val look: String, val art: DrawableResource, val bg: Color)
val ICONS = listOf(
    Ico(".MainActivity", "Lines", "Spectrum", Res.drawable.i_lines_rainbow, Color(0xFF14161A)),
    Ico(".icon.LinesMonochrome", "Lines", "Monochrome", Res.drawable.i_lines_mono, Color(0xFFF3F2ED)),
    Ico(".icon.LinesAccent", "Lines", "Accent", Res.drawable.i_lines_accent, Color(0xFF0B8A4D)),
    Ico(".icon.LinesDuotone", "Lines", "Duotone", Res.drawable.i_lines_duo, Color(0xFF2B1B3D)),
    Ico(".icon.RingsSpectrum", "Rings", "Spectrum", Res.drawable.i_rings_rainbow, Color(0xFFFFFFFF)),
    Ico(".icon.RingsMonochrome", "Rings", "Monochrome", Res.drawable.i_rings_mono, Color(0xFF000000)),
    Ico(".icon.RingsAccent", "Rings", "Accent", Res.drawable.i_rings_accent, Color(0xFFEBE1FD)),
    Ico(".icon.RingsDuotone", "Rings", "Duotone", Res.drawable.i_rings_duo, Color(0xFF0C2B33)),
    Ico(".icon.OrbitSpectrum", "Orbit", "Spectrum", Res.drawable.i_orbit_rainbow, Color(0xFF0B1030)),
    Ico(".icon.OrbitMonochrome", "Orbit", "Monochrome", Res.drawable.i_orbit_mono, Color(0xFF3A3D42)),
    Ico(".icon.OrbitAccent", "Orbit", "Accent", Res.drawable.i_orbit_accent, Color(0xFF062A4A)),
    Ico(".icon.OrbitDuotone", "Orbit", "Duotone", Res.drawable.i_orbit_duo, Color(0xFFFFF1E8)),
    Ico(".icon.BarsSpectrum", "Bars", "Spectrum", Res.drawable.i_bars_rainbow, Color(0xFFFFF6E4)),
    Ico(".icon.BarsMonochrome", "Bars", "Monochrome", Res.drawable.i_bars_mono, Color(0xFF1B1B1D)),
    Ico(".icon.BarsAccent", "Bars", "Accent", Res.drawable.i_bars_accent, Color(0xFFDE3B45)),
    Ico(".icon.BarsDuotone", "Bars", "Duotone", Res.drawable.i_bars_duo, Color(0xFFE3ECFF)),
    Ico(".icon.PulseSpectrum", "Pulse", "Spectrum", Res.drawable.i_pulse_rainbow, Color(0xFF101014)),
    Ico(".icon.PulseMonochrome", "Pulse", "Monochrome", Res.drawable.i_pulse_mono, Color(0xFFFFFFFF)),
    Ico(".icon.PulseAccent", "Pulse", "Accent", Res.drawable.i_pulse_accent, Color(0xFF16240B)),
    Ico(".icon.PulseDuotone", "Pulse", "Duotone", Res.drawable.i_pulse_duo, Color(0xFF3A0F2B)),
    Ico(".icon.GridSpectrum", "Grid", "Spectrum", Res.drawable.i_grid_rainbow, Color(0xFF1B1F2A)),
    Ico(".icon.GridMonochrome", "Grid", "Monochrome", Res.drawable.i_grid_mono, Color(0xFFECEBE7)),
    Ico(".icon.GridAccent", "Grid", "Accent", Res.drawable.i_grid_accent, Color(0xFFFFEFDB)),
    Ico(".icon.GridDuotone", "Grid", "Duotone", Res.drawable.i_grid_duo, Color(0xFF22183F)),
    Ico(".icon.SeedsSpectrum", "Seeds", "Spectrum", Res.drawable.i_seeds_rainbow, Color(0xFFFFFFFF)),
    Ico(".icon.SeedsMonochrome", "Seeds", "Monochrome", Res.drawable.i_seeds_mono, Color(0xFF2A2A2C)),
    Ico(".icon.SeedsAccent", "Seeds", "Accent", Res.drawable.i_seeds_accent, Color(0xFFD62E8D)),
    Ico(".icon.SeedsDuotone", "Seeds", "Duotone", Res.drawable.i_seeds_duo, Color(0xFFFBF0DC)),
)

