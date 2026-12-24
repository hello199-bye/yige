# 生成占位素材：9 套 look 原图/缩略图、日记人物抠图、实拍照片
# 用法：powershell -ExecutionPolicy Bypass -File gen_assets.ps1
Add-Type -AssemblyName System.Drawing

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$looksDir   = Join-Path $root "app\src\main\assets\looks"
$thumbsDir  = Join-Path $root "app\src\main\assets\thumbs"
$figuresDir = Join-Path $root "app\src\main\assets\figures"
New-Item -ItemType Directory -Force -Path $looksDir, $thumbsDir, $figuresDir | Out-Null

function New-Color([string]$hex, [int]$alpha = 255) {
    $r = [Convert]::ToInt32($hex.Substring(1,2),16)
    $g = [Convert]::ToInt32($hex.Substring(3,2),16)
    $b = [Convert]::ToInt32($hex.Substring(5,2),16)
    return [System.Drawing.Color]::FromArgb($alpha,$r,$g,$b)
}

# 每套 look 的配色：上衣 / 下装 / 鞋 / 发色
$palettes = @(
    @("#EFE7DA","#A9BFD8","#F7F5F0","#5C5148"),
    @("#EBC9D2","#F5DCE0","#D9C6DA","#6B5A50"),
    @("#D9D9D5","#707553","#EFE9DC","#4E463E"),
    @("#B9C4CE","#4C5359","#E8E2D8","#3F3A36"),
    @("#C9CBB8","#6E7355","#DCD6C8","#574F45"),
    @("#E4DDEB","#8A8478","#F2EFE9","#55493F"),
    @("#D8C4B4","#5A5148","#EFE9DC","#4A4038"),
    @("#C4CDD8","#3F4448","#E4E0D8","#38332F"),
    @("#E9E2D4","#A79E8D","#F4F1EA","#5E544A")
)

# 在画布上画人物剪影（w,h 为画布尺寸，pal 配色，transparentBg 是否透明底）
function Draw-Figure($g, [int]$w, [int]$h, $pal, [bool]$transparentBg, [string]$bg1 = "#EDE7DE", [string]$bg2 = "#DDD3C6") {
    $sx = $w / 1161.0
    $sy = $h / 2031.0

    if (-not $transparentBg) {
        $rect = New-Object System.Drawing.Rectangle(0,0,$w,$h)
        $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, (New-Color $bg1), (New-Color $bg2), 90)
        $g.FillRectangle($brush, $rect)
        $brush.Dispose()
        # 背景光斑
        $glow = New-Object System.Drawing.SolidBrush((New-Color "#FFFFFF" 60))
        $g.FillEllipse($glow, [int](120*$sx), [int](160*$sy), [int](920*$sx), [int](920*$sy))
        $glow.Dispose()
    }

    $skin = New-Color "#E4D5C3"
    $hair = New-Color $pal[3]
    $top  = New-Color $pal[0]
    $btm  = New-Color $pal[1]
    $shoe = New-Color $pal[2]
    $outline = New-Object System.Drawing.Pen((New-Color "#3C3730" 56), [float](3.0 * [Math]::Max($sx,$sy)))

    function Fill-WithOutline($brush, $path) {
        $g.FillPath($brush, $path)
        $g.DrawPath($outline, $path)
    }

    # 头发（后层）
    $hairPath = New-Object System.Drawing.Drawing2D.GraphicsPath
    $hairPath.AddEllipse([float](455*$sx), [float](130*$sy), [float](250*$sx), [float](300*$sy))
    Fill-WithOutline (New-Object System.Drawing.SolidBrush($hair)) $hairPath
    $hairPath.Dispose()

    # 脖子
    $neck = New-Object System.Drawing.Drawing2D.GraphicsPath
    $neck.AddRectangle([float](525*$sx), [float](330*$sy), [float](110*$sx), [float](130*$sy))
    Fill-WithOutline (New-Object System.Drawing.SolidBrush($skin)) $neck
    $neck.Dispose()

    # 头
    $head = New-Object System.Drawing.Drawing2D.GraphicsPath
    $head.AddEllipse([float](480*$sx), [float](180*$sy), [float](200*$sx), [float](250*$sy))
    Fill-WithOutline (New-Object System.Drawing.SolidBrush($skin)) $head
    $head.Dispose()

    # 上衣（躯干 + 袖）
    $torso = New-Object System.Drawing.Drawing2D.GraphicsPath
    $torso.AddPolygon([System.Drawing.PointF[]]@(
        (New-Object System.Drawing.PointF([float](420*$sx), [float](470*$sy))),
        (New-Object System.Drawing.PointF([float](740*$sx), [float](470*$sy))),
        (New-Object System.Drawing.PointF([float](720*$sx), [float](920*$sy))),
        (New-Object System.Drawing.PointF([float](440*$sx), [float](920*$sy)))
    ))
    Fill-WithOutline (New-Object System.Drawing.SolidBrush($top)) $torso
    $torso.Dispose()
    # 袖
    foreach ($side in @(@(340,480,430,880), @(730,480,820,880))) {
        $arm = New-Object System.Drawing.Drawing2D.GraphicsPath
        $arm.AddPolygon([System.Drawing.PointF[]]@(
            (New-Object System.Drawing.PointF([float](($side[0])*$sx), [float](($side[1])*$sy))),
            (New-Object System.Drawing.PointF([float](($side[2])*$sx), [float](($side[1])*$sy))),
            (New-Object System.Drawing.PointF([float](($side[2]+10)*$sx), [float](($side[3])*$sy))),
            (New-Object System.Drawing.PointF([float](($side[0]-10)*$sx), [float](($side[3])*$sy)))
        ))
        Fill-WithOutline (New-Object System.Drawing.SolidBrush($top)) $arm
        $arm.Dispose()
        # 手
        $hand = New-Object System.Drawing.Drawing2D.GraphicsPath
        $hand.AddEllipse([float](($side[0]-14)*$sx), [float](($side[3]-6)*$sy), [float](58*$sx), [float](78*$sy))
        Fill-WithOutline (New-Object System.Drawing.SolidBrush($skin)) $hand
        $hand.Dispose()
    }

    # 下装
    $legs = New-Object System.Drawing.Drawing2D.GraphicsPath
    $legs.AddPolygon([System.Drawing.PointF[]]@(
        (New-Object System.Drawing.PointF([float](455*$sx), [float](900*$sy))),
        (New-Object System.Drawing.PointF([float](705*$sx), [float](900*$sy))),
        (New-Object System.Drawing.PointF([float](680*$sx), [float](1780*$sy))),
        (New-Object System.Drawing.PointF([float](600*$sx), [float](1780*$sy))),
        (New-Object System.Drawing.PointF([float](580*$sx), [float](1230*$sy))),
        (New-Object System.Drawing.PointF([float](560*$sx), [float](1780*$sy))),
        (New-Object System.Drawing.PointF([float](480*$sx), [float](1780*$sy)))
    ))
    Fill-WithOutline (New-Object System.Drawing.SolidBrush($btm)) $legs
    $legs.Dispose()

    # 鞋
    foreach ($fx in @(415, 565)) {
        $foot = New-Object System.Drawing.Drawing2D.GraphicsPath
        $foot.AddPolygon([System.Drawing.PointF[]]@(
            (New-Object System.Drawing.PointF([float](($fx)*$sx), [float](1770*$sy))),
            (New-Object System.Drawing.PointF([float](($fx+150)*$sx), [float](1770*$sy))),
            (New-Object System.Drawing.PointF([float](($fx+165)*$sx), [float](1900*$sy))),
            (New-Object System.Drawing.PointF([float](($fx-10)*$sx), [float](1900*$sy)))
        ))
        Fill-WithOutline (New-Object System.Drawing.SolidBrush($shoe)) $foot
        $foot.Dispose()
    }

    $outline.Dispose()
}

# 9 套 look 原图 + 缩略图
for ($i = 0; $i -lt 9; $i++) {
    $pal = $palettes[$i]
    $bmp = New-Object System.Drawing.Bitmap(1161, 2031, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    Draw-Figure $g 1161 2031 $pal $true
    $g.Dispose()
    $bmp.Save((Join-Path $looksDir ("look-{0}.png" -f ($i+1))), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()

    $thumb = New-Object System.Drawing.Bitmap(340, 595, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $tg = [System.Drawing.Graphics]::FromImage($thumb)
    $tg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    Draw-Figure $tg 340 595 $pal $true
    $tg.Dispose()
    $thumb.Save((Join-Path $thumbsDir ("look-{0}.png" -f ($i+1))), [System.Drawing.Imaging.ImageFormat]::Png)
    $thumb.Dispose()
    Write-Host ("look-{0} done" -f ($i+1))
}

# 日记人物抠图（透明底）+ 实拍照片
$figPalettes = @(
    @("#EFE7DA","#A9BFD8","#F7F5F0","#5C5148"),
    @("#EBC9D2","#F5DCE0","#D9C6DA","#6B5A50"),
    @("#D9D9D5","#707553","#EFE9DC","#4E463E")
)
$figNames = @("a","b","c")
$photoBgs = @(@("#F2ECE2","#E0D5C6"), @("#F5EBEC","#E4D2D6"), @("#EFEEE6","#D8D4C4"))
for ($i = 0; $i -lt 3; $i++) {
    $pal = $figPalettes[$i]
    $fig = New-Object System.Drawing.Bitmap(900, 1500, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $fg = [System.Drawing.Graphics]::FromImage($fig)
    $fg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    Draw-Figure $fg 900 1500 $pal $true
    $fg.Dispose()
    $fig.Save((Join-Path $figuresDir ("figure-{0}.png" -f $figNames[$i])), [System.Drawing.Imaging.ImageFormat]::Png)
    $fig.Dispose()

    $photo = New-Object System.Drawing.Bitmap(900, 1200, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $pg = [System.Drawing.Graphics]::FromImage($photo)
    $pg.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    Draw-Figure $pg 900 1200 $pal $false $photoBgs[$i][0] $photoBgs[$i][1]
    $pg.Dispose()
    $photo.Save((Join-Path $figuresDir ("photo-{0}.jpg" -f $figNames[$i])), [System.Drawing.Imaging.ImageFormat]::Jpeg)
    $photo.Dispose()
    Write-Host ("figure-{0} / photo-{0} done" -f $figNames[$i])
}
Write-Host "ALL DONE"
