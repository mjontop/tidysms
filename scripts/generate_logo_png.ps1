Add-Type -AssemblyName System.Drawing

$size = 256
$bmp = New-Object System.Drawing.Bitmap $size, $size
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.Clear([System.Drawing.Color]::Transparent)

# Scale factor from 108 to 256
$scale = 256.0 / 108.0

# 1. Background squircle
$gp = New-Object System.Drawing.Drawing2D.GraphicsPath
$r = [float](22.0 * $scale)
$x = [float](4.0 * $scale)
$y = [float](4.0 * $scale)
$w = [float](100.0 * $scale)
$h = [float](100.0 * $scale)

$gp.AddArc($x, $y, $r * 2, $r * 2, 180, 90)
$gp.AddArc($x + $w - $r * 2, $y, $r * 2, $r * 2, 270, 90)
$gp.AddArc($x + $w - $r * 2, $y + $h - $r * 2, $r * 2, $r * 2, 0, 90)
$gp.AddArc($x, $y + $h - $r * 2, $r * 2, $r * 2, 90, 90)
$gp.CloseFigure()

$bgBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 13, 14, 20))
$g.FillPath($bgBrush, $gp)

$borderPen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(180, 116, 128, 236), [float](1.5 * $scale))
$g.DrawPath($borderPen, $gp)

# 2. Ambient glow circles
$glowBrush1 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(70, 94, 106, 210))
$g.FillEllipse($glowBrush1, [float]((54 - 36) * $scale), [float]((54 - 36) * $scale), [float](72 * $scale), [float](72 * $scale))

$glowBrush2 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(35, 129, 140, 248))
$g.FillEllipse($glowBrush2, [float]((54 - 22) * $scale), [float]((54 - 22) * $scale), [float](44 * $scale), [float](44 * $scale))

# 3. Speech bubble
$bubblePath = New-Object System.Drawing.Drawing2D.GraphicsPath

# Bubble coordinates matching vector drawable exactly:
# M39,32 L69,32 A7,7 0 0,1 76,39 L76,61 A7,7 0 0,1 69,68 L49,68 L34,77 C32.6,77.8 32,76.8 32,75.2 L32,39 A7,7 0 0,1 39,32 Z
$br = [float](7.0 * $scale)
$bubblePath.AddArc([float](62 * $scale), [float](32 * $scale), [float](14 * $scale), [float](14 * $scale), 270, 90)
$bubblePath.AddArc([float](62 * $scale), [float](54 * $scale), [float](14 * $scale), [float](14 * $scale), 0, 90)
$bubblePath.AddLine([float](49 * $scale), [float](68 * $scale), [float](34 * $scale), [float](77 * $scale))
$bubblePath.AddLine([float](34 * $scale), [float](77 * $scale), [float](32 * $scale), [float](75.2 * $scale))
$bubblePath.AddLine([float](32 * $scale), [float](75.2 * $scale), [float](32 * $scale), [float](39 * $scale))
$bubblePath.AddArc([float](32 * $scale), [float](32 * $scale), [float](14 * $scale), [float](14 * $scale), 180, 90)
$bubblePath.CloseFigure()

$bubbleFill = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 31, 34, 46))
$g.FillPath($bubbleFill, $bubblePath)

$bubblePen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(255, 116, 128, 236), [float](2.2 * $scale))
$bubblePen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
$g.DrawPath($bubblePen, $bubblePath)

# 4 Tracks
function DrawTrack($yVal, $wVal, $c) {
    $tx = [float](44.0 * $scale)
    $ty = [float]($yVal * $scale)
    $tw = [float]($wVal * $scale)
    $th = [float](3.2 * $scale)
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $p.AddArc($tx, $ty, $th, $th, 90, 180)
    $p.AddArc($tx + $tw - $th, $ty, $th, $th, 270, 180)
    $p.CloseFigure()
    $b = New-Object System.Drawing.SolidBrush $c
    $g.FillPath($b, $p)
}

DrawTrack 38 20 ([System.Drawing.Color]::FromArgb(255, 255, 255, 255))
DrawTrack 45 14 ([System.Drawing.Color]::FromArgb(255, 199, 210, 254))
DrawTrack 52 10 ([System.Drawing.Color]::FromArgb(255, 165, 180, 252))
DrawTrack 59 6  ([System.Drawing.Color]::FromArgb(255, 129, 140, 248))

# Beacon dot
$beaconBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 129, 140, 248))
$g.FillEllipse($beaconBrush, [float](55.0 * $scale), [float](58.5 * $scale), [float](4.0 * $scale), [float](4.0 * $scale))

# Ensure art directory exists
if (-not (Test-Path "art")) { New-Item -ItemType Directory -Path "art" }
$bmp.Save("art/logo.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()
Write-Host "art/logo.png created successfully"
