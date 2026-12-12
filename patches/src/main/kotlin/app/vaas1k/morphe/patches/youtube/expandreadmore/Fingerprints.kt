package app.vaas1k.morphe.patches.youtube.expandreadmore

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

internal object TextComponentConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        string("TextComponent")
    )
)

internal object TextComponentOnCreateLayoutFingerprint : Fingerprint(
    classFingerprint = TextComponentConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        string("…")
    )
)

internal object TextViewComponentConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        string("TextViewComponent")
    )
)

internal object TextViewComponentOnMeasureFingerprint : Fingerprint(
    classFingerprint = TextViewComponentConstructorFingerprint,
    returnType = "V",
    parameters = listOf("L", "L", "I", "I", "L", "L"),
    filters = listOf(
        string("…")
    )
)

internal object TextViewComponentOnBoundsDefinedFingerprint : Fingerprint(
    classFingerprint = TextViewComponentConstructorFingerprint,
    returnType = "V",
    parameters = listOf("L", "L", "L"),
    filters = listOf(
        string("…")
    )
)

internal object TextViewComponentOnMountFingerprint : Fingerprint(
    classFingerprint = TextViewComponentConstructorFingerprint,
    returnType = "V",
    parameters = listOf("L", "Ljava/lang/Object;", "L"),
    filters = listOf(
        string("…")
    )
)

internal object ExpandableTextComponentConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        string("ExpandableTextComponent")
    )
)

internal object ExpandableTextComponentInitialStateFingerprint : Fingerprint(
    classFingerprint = ExpandableTextComponentConstructorFingerprint,
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Ljava/lang/Boolean;",
            name = "FALSE"
        )
    )
)

internal object YouTubeTextViewTruncateConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        string("YouTubeTextView.maybeTruncateAndAppendText")
    )
)

internal object YouTubeTextViewTruncateRunFingerprint : Fingerprint(
    classFingerprint = YouTubeTextViewTruncateConstructorFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(name = "removeGlobalOnLayoutListener")
    )
)

internal object MultiplatformTextLayoutFingerprint : Fingerprint(
    returnType = "Landroid/text/Layout;",
    filters = listOf(
        methodCall(
            definingClass = "Lcom/google/android/libraries/multiplatform/elements/text/experimental/Paragraph;",
            name = "jniGetParagraphStyleLineClamp"
        )
    )
)

internal object ParagraphHasTruncatedAltFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/multiplatform/elements/text/experimental/Paragraph;",
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        methodCall(name = "jniHasTruncatedAlt")
    )
)
