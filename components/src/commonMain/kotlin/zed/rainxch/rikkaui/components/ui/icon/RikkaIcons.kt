package zed.rainxch.rikkaui.components.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// ─── Icon Library ───────────────────────────────────────────

public object RikkaIcons {
    // ── Shared builder helpers ──────────────────────────────

    private inline fun lucideIcon(
        name: String,
        crossinline block: ImageVector.Builder.() -> Unit,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply(block)
            .build()

    // ── Chevrons ────────────────────────────────────────────

    public val ChevronRight: ImageVector by lazy {
        lucideIcon("ChevronRight") {
            strokePath {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    public val ChevronDown: ImageVector by lazy {
        lucideIcon("ChevronDown") {
            strokePath {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    public val ChevronLeft: ImageVector by lazy {
        lucideIcon("ChevronLeft") {
            strokePath {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    public val ChevronUp: ImageVector by lazy {
        lucideIcon("ChevronUp") {
            strokePath {
                moveTo(18f, 15f)
                lineTo(12f, 9f)
                lineTo(6f, 15f)
            }
        }
    }

    // ── Actions ─────────────────────────────────────────────

    public val Check: ImageVector by lazy {
        lucideIcon("Check") {
            strokePath {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }
    }

    public val X: ImageVector by lazy {
        lucideIcon("X") {
            strokePath {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }
    }

    public val Plus: ImageVector by lazy {
        lucideIcon("Plus") {
            strokePath {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
            }
            strokePath {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    public val Minus: ImageVector by lazy {
        lucideIcon("Minus") {
            strokePath {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    // ── Search ──────────────────────────────────────────────

    public val Search: ImageVector by lazy {
        lucideIcon("Search") {
            strokePath {
                circle(11f, 11f, 8f)
            }
            strokePath {
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }
    }

    // ── Arrows ──────────────────────────────────────────────

    public val ArrowLeft: ImageVector by lazy {
        lucideIcon("ArrowLeft") {
            strokePath {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
            }
            strokePath {
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
        }
    }

    public val ArrowRight: ImageVector by lazy {
        lucideIcon("ArrowRight") {
            strokePath {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
            strokePath {
                moveTo(12f, 5f)
                lineTo(19f, 12f)
                lineTo(12f, 19f)
            }
        }
    }

    public val ArrowUp: ImageVector by lazy {
        lucideIcon("ArrowUp") {
            strokePath {
                moveTo(12f, 19f)
                lineTo(12f, 5f)
            }
            strokePath {
                moveTo(5f, 12f)
                lineTo(12f, 5f)
                lineTo(19f, 12f)
            }
        }
    }

    public val ArrowDown: ImageVector by lazy {
        lucideIcon("ArrowDown") {
            strokePath {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
            }
            strokePath {
                moveTo(19f, 12f)
                lineTo(12f, 19f)
                lineTo(5f, 12f)
            }
        }
    }

    // ── Menu / More ─────────────────────────────────────────

    public val Menu: ImageVector by lazy {
        lucideIcon("Menu") {
            strokePath {
                moveTo(3f, 4f)
                lineTo(21f, 4f)
            }
            strokePath {
                moveTo(3f, 12f)
                lineTo(21f, 12f)
            }
            strokePath {
                moveTo(3f, 20f)
                lineTo(21f, 20f)
            }
        }
    }

    public val MoreHorizontal: ImageVector by lazy {
        lucideIcon("MoreHorizontal") {
            fillPath {
                circle(5f, 12f, 1f)
                circle(12f, 12f, 1f)
                circle(19f, 12f, 1f)
            }
        }
    }

    public val MoreVertical: ImageVector by lazy {
        lucideIcon("MoreVertical") {
            fillPath {
                circle(12f, 5f, 1f)
                circle(12f, 12f, 1f)
                circle(12f, 19f, 1f)
            }
        }
    }

    // ── Communication ───────────────────────────────────────

    public val Mail: ImageVector by lazy {
        lucideIcon("Mail") {
            strokePath {
                roundedRect(2f, 4f, 20f, 16f, 2f)
            }
            strokePath {
                moveTo(22f, 7f)
                lineTo(12f, 13f)
                lineTo(2f, 7f)
            }
        }
    }

    public val Send: ImageVector by lazy {
        lucideIcon("Send") {
            strokePath {
                moveTo(22f, 2f)
                lineTo(11f, 13f)
            }
            strokePath {
                moveTo(22f, 2f)
                lineTo(15f, 22f)
                lineTo(11f, 13f)
                lineTo(2f, 9f)
                lineTo(22f, 2f)
                close()
            }
        }
    }

    // ── People ──────────────────────────────────────────────

    public val User: ImageVector by lazy {
        lucideIcon("User") {
            strokePath {
                circle(12f, 8f, 5f)
            }
            strokePath {
                moveTo(20f, 21f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 4f, 21f)
            }
        }
    }

    // ── Feedback / Social ───────────────────────────────────

    public val Heart: ImageVector by lazy {
        lucideIcon("Heart") {
            strokePath {
                moveTo(19f, 14f)
                curveTo(20.49f, 12.54f, 22f, 10.79f, 22f, 8.5f)
                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.5f, 3f)
                curveTo(14.74f, 3f, 13.5f, 3.5f, 12f, 5f)
                curveTo(10.5f, 3.5f, 9.26f, 3f, 7.5f, 3f)
                arcTo(5.5f, 5.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2f, 8.5f)
                curveTo(2f, 10.8f, 3.5f, 12.55f, 5f, 14f)
                lineTo(12f, 21f)
                close()
            }
        }
    }

    public val Star: ImageVector by lazy {
        lucideIcon("Star") {
            strokePath {
                moveTo(12f, 2f)
                lineTo(15.09f, 8.26f)
                lineTo(22f, 9.27f)
                lineTo(17f, 14.14f)
                lineTo(18.18f, 21.02f)
                lineTo(12f, 17.77f)
                lineTo(5.82f, 21.02f)
                lineTo(7f, 14.14f)
                lineTo(2f, 9.27f)
                lineTo(8.91f, 8.26f)
                close()
            }
        }
    }

    // ── Visibility ──────────────────────────────────────────

    public val Eye: ImageVector by lazy {
        lucideIcon("Eye") {
            strokePath {
                moveTo(2f, 12f)
                curveTo(2f, 12f, 5f, 5f, 12f, 5f)
                curveTo(19f, 5f, 22f, 12f, 22f, 12f)
                curveTo(22f, 12f, 19f, 19f, 12f, 19f)
                curveTo(5f, 19f, 2f, 12f, 2f, 12f)
                close()
            }
            strokePath {
                circle(12f, 12f, 3f)
            }
        }
    }

    // ── Editing ─────────────────────────────────────────────

    public val Copy: ImageVector by lazy {
        lucideIcon("Copy") {
            strokePath {
                roundedRect(9f, 9f, 11f, 11f, 2f)
            }
            strokePath {
                moveTo(5f, 15f)
                lineTo(4f, 15f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 13f)
                lineTo(2f, 4f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4f, 2f)
                lineTo(13f, 2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 4f)
                lineTo(15f, 5f)
            }
        }
    }

    public val Trash: ImageVector by lazy {
        lucideIcon("Trash") {
            strokePath {
                moveTo(3f, 6f)
                lineTo(5f, 6f)
                lineTo(21f, 6f)
            }
            strokePath {
                moveTo(19f, 6f)
                lineTo(19f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 22f)
                lineTo(7f, 22f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 20f)
                lineTo(5f, 6f)
            }
            strokePath {
                moveTo(8f, 6f)
                lineTo(8f, 4f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10f, 2f)
                lineTo(14f, 2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 4f)
                lineTo(16f, 6f)
            }
        }
    }

    public val Edit: ImageVector by lazy {
        lucideIcon("Edit") {
            strokePath {
                moveTo(17f, 3f)
                arcTo(
                    2.85f,
                    2.83f,
                    0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    21f,
                    7f,
                )
                lineTo(7.5f, 20.5f)
                lineTo(2f, 22f)
                lineTo(3.5f, 16.5f)
                close()
            }
        }
    }

    // ── File transfer ───────────────────────────────────────

    public val Download: ImageVector by lazy {
        lucideIcon("Download") {
            strokePath {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 19f)
                lineTo(3f, 15f)
            }
            strokePath {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
            }
            strokePath {
                moveTo(12f, 15f)
                lineTo(12f, 3f)
            }
        }
    }

    public val Upload: ImageVector by lazy {
        lucideIcon("Upload") {
            strokePath {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 19f)
                lineTo(3f, 15f)
            }
            strokePath {
                moveTo(17f, 8f)
                lineTo(12f, 3f)
                lineTo(7f, 8f)
            }
            strokePath {
                moveTo(12f, 3f)
                lineTo(12f, 15f)
            }
        }
    }

    // ── Theme ───────────────────────────────────────────────

    public val Sun: ImageVector by lazy {
        lucideIcon("Sun") {
            strokePath { circle(12f, 12f, 5f) }
            strokePath {
                moveTo(12f, 1f)
                lineTo(12f, 3f)
            }
            strokePath {
                moveTo(12f, 21f)
                lineTo(12f, 23f)
            }
            strokePath {
                moveTo(4.22f, 4.22f)
                lineTo(5.64f, 5.64f)
            }
            strokePath {
                moveTo(18.36f, 18.36f)
                lineTo(19.78f, 19.78f)
            }
            strokePath {
                moveTo(1f, 12f)
                lineTo(3f, 12f)
            }
            strokePath {
                moveTo(21f, 12f)
                lineTo(23f, 12f)
            }
            strokePath {
                moveTo(4.22f, 19.78f)
                lineTo(5.64f, 18.36f)
            }
            strokePath {
                moveTo(18.36f, 5.64f)
                lineTo(19.78f, 4.22f)
            }
        }
    }

    public val Moon: ImageVector by lazy {
        lucideIcon("Moon") {
            strokePath {
                moveTo(12f, 3f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = false, 21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 3f)
                close()
            }
        }
    }

    // ── Settings ────────────────────────────────────────────

    public val Settings: ImageVector by lazy {
        lucideIcon("Settings") {
            strokePath { circle(12f, 12f, 3f) }
            strokePath {
                moveTo(12.22f, 2f)
                lineTo(11.78f, 2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.78f, 4f)
                lineTo(9.78f, 4.18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.78f, 5.91f)
                lineTo(8.35f, 6.16f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.35f, 6.16f)
                lineTo(6.2f, 6.08f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.47f, 6.81f)
                lineTo(3.25f, 7.19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.98f, 9.92f)
                lineTo(4.13f, 10.02f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.13f, 11.74f)
                lineTo(5.13f, 12.25f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.13f, 13.99f)
                lineTo(3.98f, 14.08f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.25f, 16.81f)
                lineTo(3.47f, 17.19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6.2f, 17.92f)
                lineTo(6.35f, 17.84f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.35f, 17.84f)
                lineTo(8.78f, 18.09f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.78f, 19.82f)
                lineTo(9.78f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 11.78f, 22f)
                lineTo(12.22f, 22f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14.22f, 20f)
                lineTo(14.22f, 19.82f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.22f, 18.09f)
                lineTo(15.65f, 17.84f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.65f, 17.84f)
                lineTo(17.8f, 17.92f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.53f, 17.19f)
                lineTo(20.75f, 16.81f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.02f, 14.08f)
                lineTo(19.87f, 13.99f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.87f, 12.25f)
                lineTo(18.87f, 11.74f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.87f, 10.02f)
                lineTo(20.02f, 9.92f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.75f, 7.19f)
                lineTo(20.53f, 6.81f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17.8f, 6.08f)
                lineTo(17.65f, 6.16f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.65f, 6.16f)
                lineTo(15.22f, 5.91f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.22f, 4.18f)
                lineTo(14.22f, 4f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12.22f, 2f)
                close()
            }
        }
    }

    // ── Home / Voice / Status / PromptKit ───────────────────

    public val Home: ImageVector by lazy {
        lucideIcon("Home") {
            strokePath {
                moveTo(3f, 9f)
                lineTo(12f, 2f)
                lineTo(21f, 9f)
                lineTo(21f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 22f)
                lineTo(5f, 22f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 20f)
                close()
            }
            strokePath {
                moveTo(9f, 22f)
                lineTo(9f, 12f)
                lineTo(15f, 12f)
                lineTo(15f, 22f)
            }
        }
    }

    public val Phone: ImageVector by lazy {
        lucideIcon("Phone") {
            strokePath {
                moveTo(22f, 16.92f)
                lineTo(22f, 19.92f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.82f, 21.92f)
                arcTo(19.79f, 19.79f, 0f, isMoreThanHalf = false, isPositiveArc = true, 11.19f, 18.85f)
                arcTo(19.5f, 19.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.19f, 12.85f)
                arcTo(19.79f, 19.79f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2.12f, 4.18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.11f, 2f)
                lineTo(7.11f, 2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.11f, 3.72f)
                lineTo(9.81f, 6.53f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.36f, 8.64f)
                lineTo(8.09f, 9.91f)
                arcTo(16f, 16f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14.09f, 15.91f)
                lineTo(15.36f, 14.64f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.47f, 14.19f)
                lineTo(20.28f, 14.89f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 22f, 16.92f)
                close()
            }
        }
    }

    public val Mic: ImageVector by lazy {
        lucideIcon("Mic") {
            strokePath { roundedRect(9f, 2f, 6f, 11f, 3f) }
            strokePath {
                moveTo(19f, 10f)
                lineTo(19f, 12f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 12f)
                lineTo(5f, 10f)
            }
            strokePath {
                moveTo(12f, 19f)
                lineTo(12f, 22f)
            }
        }
    }

    public val CheckCircle: ImageVector by lazy {
        lucideIcon("CheckCircle") {
            strokePath { circle(12f, 12f, 10f) }
            strokePath {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 10f)
            }
        }
    }

    public val CloseCircle: ImageVector by lazy {
        lucideIcon("CloseCircle") {
            strokePath { circle(12f, 12f, 10f) }
            strokePath {
                moveTo(15f, 9f)
                lineTo(9f, 15f)
            }
            strokePath {
                moveTo(9f, 9f)
                lineTo(15f, 15f)
            }
        }
    }

    public val AlertCircle: ImageVector by lazy {
        lucideIcon("AlertCircle") {
            strokePath { circle(12f, 12f, 10f) }
            strokePath {
                moveTo(12f, 8f)
                lineTo(12f, 12f)
            }
            strokePath {
                moveTo(12f, 16f)
                lineTo(12.01f, 16f)
            }
        }
    }

    public val AlertTriangle: ImageVector by lazy {
        lucideIcon("AlertTriangle") {
            strokePath {
                moveTo(10.29f, 3.86f)
                lineTo(1.82f, 18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.53f, 21f)
                lineTo(20.47f, 21f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 22.18f, 18f)
                lineTo(13.71f, 3.86f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.29f, 3.86f)
                close()
            }
            strokePath {
                moveTo(12f, 9f)
                lineTo(12f, 13f)
            }
            strokePath {
                moveTo(12f, 17f)
                lineTo(12.01f, 17f)
            }
        }
    }

    public val Info: ImageVector by lazy {
        lucideIcon("Info") {
            strokePath { circle(12f, 12f, 10f) }
            strokePath {
                moveTo(12f, 16f)
                lineTo(12f, 12f)
            }
            strokePath {
                moveTo(12f, 8f)
                lineTo(12.01f, 8f)
            }
        }
    }

    public val ThumbUp: ImageVector by lazy {
        lucideIcon("ThumbUp") {
            strokePath {
                moveTo(7f, 10f)
                lineTo(7f, 22f)
            }
            strokePath {
                moveTo(15f, 5.88f)
                lineTo(14f, 10f)
                lineTo(19.83f, 10f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 21.75f, 12.56f)
                lineTo(19.42f, 20.56f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 22f)
                lineTo(4f, 22f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2f, 20f)
                lineTo(2f, 12f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4f, 10f)
                lineTo(6.76f, 10f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 8.55f, 8.89f)
                lineTo(12f, 2f)
                arcTo(3.13f, 3.13f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 5.88f)
                close()
            }
        }
    }

    public val ThumbDown: ImageVector by lazy {
        lucideIcon("ThumbDown") {
            strokePath {
                moveTo(17f, 14f)
                lineTo(17f, 2f)
            }
            strokePath {
                moveTo(9f, 18.12f)
                lineTo(10f, 14f)
                lineTo(4.17f, 14f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2.25f, 11.44f)
                lineTo(4.58f, 3.44f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.5f, 2f)
                lineTo(20f, 2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 22f, 4f)
                lineTo(22f, 12f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20f, 14f)
                lineTo(17.24f, 14f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15.45f, 15.11f)
                lineTo(12f, 22f)
                arcTo(3.13f, 3.13f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9f, 18.12f)
                close()
            }
        }
    }

    public val ExternalLink: ImageVector by lazy {
        lucideIcon("ExternalLink") {
            strokePath {
                moveTo(15f, 3f)
                lineTo(21f, 3f)
                lineTo(21f, 9f)
            }
            strokePath {
                moveTo(10f, 14f)
                lineTo(21f, 3f)
            }
            strokePath {
                moveTo(18f, 13f)
                lineTo(18f, 19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 19f)
                lineTo(3f, 8f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 6f)
                lineTo(11f, 6f)
            }
        }
    }

    public val Terminal: ImageVector by lazy {
        lucideIcon("Terminal") {
            strokePath {
                moveTo(4f, 17f)
                lineTo(10f, 11f)
                lineTo(4f, 5f)
            }
            strokePath {
                moveTo(12f, 19f)
                lineTo(20f, 19f)
            }
        }
    }

    public val Sparkles: ImageVector by lazy {
        lucideIcon("Sparkles") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(13.9f, 8.1f)
                lineTo(19f, 10f)
                lineTo(13.9f, 11.9f)
                lineTo(12f, 17f)
                lineTo(10.1f, 11.9f)
                lineTo(5f, 10f)
                lineTo(10.1f, 8.1f)
                close()
            }
            strokePath {
                moveTo(19f, 15f)
                lineTo(19f, 21f)
            }
            strokePath {
                moveTo(16f, 18f)
                lineTo(22f, 18f)
            }
        }
    }
}

// ── Private extension helpers ───────────────────────────────

private inline fun ImageVector.Builder.strokePath(crossinline block: PathBuilder.() -> Unit) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}

private inline fun ImageVector.Builder.fillPath(crossinline block: PathBuilder.() -> Unit) {
    path(
        fill = SolidColor(Color.Black),
        pathBuilder = block,
    )
}

// Draws a circle using two 180-degree arcs
private fun PathBuilder.circle(
    cx: Float,
    cy: Float,
    r: Float,
) {
    moveTo(cx + r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
    close()
}

// Draws a rounded rectangle from arc segments
private fun PathBuilder.roundedRect(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    r: Float,
) {
    val right = x + w
    val bottom = y + h
    moveTo(x + r, y)
    lineTo(right - r, y)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, right, y + r)
    lineTo(right, bottom - r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, right - r, bottom)
    lineTo(x + r, bottom)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x, bottom - r)
    lineTo(x, y + r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x + r, y)
    close()
}
