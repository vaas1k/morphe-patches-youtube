package app.vaas1k.morphe.patches.youtube.expandreadmore

import app.morphe.patcher.Match
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.findFreeRegister
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.vaas1k.morphe.patches.shared.Constants.COMPATIBILITY_YOUTUBE
import app.vaas1k.morphe.patches.shared.appendAddOnPreferences
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val EXTENSION_CLASS = "Lapp/vaas1k/morphe/extension/youtube/ExpandReadMore;"

private const val PREFERENCES = """<screen key="morphe_general_screen">
        <SwitchPreference xmlns:android="http://schemas.android.com/apk/res/android"
            android:key="morphe_expand_read_more" android:defaultValue="true"
            android:title="Expand Read more text"
            android:summaryOn="Truncated text under Read more is shown in full"
            android:summaryOff="Truncated text uses default Read more truncation" />
    </screen>"""

private fun MutableMethod.isTextUtilsIsEmptyCall(index: Int): Boolean {
    val ins = getInstruction(index)
    if (ins.opcode != Opcode.INVOKE_STATIC) return false
    val ref = ins.getReference<MethodReference>() ?: return false
    return ref.definingClass == "Landroid/text/TextUtils;" &&
        ref.name == "isEmpty" &&
        ref.parameterTypes.map { it.toString() } == listOf("Ljava/lang/CharSequence;")
}

/**
 * Patches Litho `TextComponent` (`Lvfh;->aC`) so texts with a "Read more" truncation label
 * render with `maxLines = Integer.MAX_VALUE` and no custom ellipsis text.
 */
private fun patchTextComponent() {
    val match = TextComponentOnCreateLayoutFingerprint.match()
    val method = match.method
    val ellipsisIndex = match.instructionMatches.first().index
    val lastIndex = method.instructions.lastIndex

    val firstIsEmptyIndex = (ellipsisIndex - 1 downTo 0).firstOrNull { method.isTextUtilsIsEmptyCall(it) }
        ?: throw PatchException("Could not find first TextUtils.isEmpty call in ${method.definingClass}")
    val truncReg = method.getInstruction<FiveRegisterInstruction>(firstIsEmptyIndex).registerC

    val ifLezIndex = (firstIsEmptyIndex + 1..lastIndex).firstOrNull {
        method.getInstruction(it).opcode == Opcode.IF_LEZ
    } ?: throw PatchException("Could not find maxLines IF_LEZ guard in ${method.definingClass}")

    val maxLinesIputIndex = (ifLezIndex + 1..minOf(ifLezIndex + 6, lastIndex)).firstOrNull { index ->
        val ins = method.getInstruction(index)
        ins.opcode == Opcode.IPUT && ins.getReference<FieldReference>()?.type == "I"
    } ?: throw PatchException("Could not find maxLines IPUT in ${method.definingClass}")
    val maxLinesReg = method.getInstruction<TwoRegisterInstruction>(maxLinesIputIndex).registerA

    val secondIsEmptyIndex = (ellipsisIndex + 1..lastIndex).firstOrNull { method.isTextUtilsIsEmptyCall(it) }
        ?: throw PatchException("Could not find second TextUtils.isEmpty call in ${method.definingClass}")
    val truncReg2 = method.getInstruction<FiveRegisterInstruction>(secondIsEmptyIndex).registerC

    val customEllipsisIputIndex = (secondIsEmptyIndex + 1..minOf(secondIsEmptyIndex + 6, lastIndex)).firstOrNull { index ->
        val ins = method.getInstruction(index)
        ins.opcode == Opcode.IPUT_OBJECT && ins.getReference<FieldReference>()?.type == "Ljava/lang/CharSequence;"
    } ?: throw PatchException("Could not find customEllipsis IPUT_OBJECT in ${method.definingClass}")

    // Insert at higher index first so earlier indices remain valid.
    method.addInstructionsAtControlFlowLabel(
        customEllipsisIputIndex,
        """
            invoke-static { v$truncReg2 }, $EXTENSION_CLASS->overrideTruncationText(Ljava/lang/CharSequence;)Ljava/lang/CharSequence;
            move-result-object v$truncReg2
        """
    )

    method.addInstructionsAtControlFlowLabel(
        maxLinesIputIndex,
        """
            invoke-static { v$maxLinesReg, v$truncReg }, $EXTENSION_CLASS->overrideMaxLines(ILjava/lang/CharSequence;)I
            move-result v$maxLinesReg
        """
    )
}

/**
 * Patches Litho `TextViewComponent` measure and bounds-defined passes (`Lvfk;->ah`, `Lvfk;->ag`)
 * so `maxLines` becomes `Integer.MAX_VALUE` whenever a "Read more" truncation label is present.
 */
private fun patchTextViewComponentLayout(match: Match) {
    val method = match.method
    val ellipsisIndex = match.instructionMatches.first().index
    val lastIndex = method.instructions.lastIndex
    val truncReg = method.getInstruction<OneRegisterInstruction>(ellipsisIndex).registerA

    val maxIntIndex = (ellipsisIndex + 1..minOf(ellipsisIndex + 25, lastIndex)).firstOrNull { index ->
        val ins = method.getInstruction(index)
        ins.opcode == Opcode.CONST && (ins as? NarrowLiteralInstruction)?.narrowLiteral == Int.MAX_VALUE
    } ?: return

    val moveResultIndex = (maxIntIndex - 1 downTo maxOf(ellipsisIndex + 1, maxIntIndex - 5)).firstOrNull {
        method.getInstruction(it).opcode == Opcode.MOVE_RESULT
    } ?: return
    val maxLinesReg = method.getInstruction<OneRegisterInstruction>(moveResultIndex).registerA

    if (truncReg < 16 && maxLinesReg < 16) {
        method.addInstructions(
            moveResultIndex + 1,
            """
                invoke-static { v$maxLinesReg, v$truncReg }, $EXTENSION_CLASS->overrideMaxLines(ILjava/lang/CharSequence;)I
                move-result v$maxLinesReg
            """
        )
    }
}

private fun patchTextViewComponentMount() {
    val match = TextViewComponentOnMountFingerprint.matchOrNull() ?: return
    val method = match.method
    val ellipsisIndex = match.instructionMatches.first().index
    val lastIndex = method.instructions.lastIndex

    val mountTextIndex = (ellipsisIndex + 1..lastIndex).firstOrNull { index ->
        val ins = method.getInstruction(index)
        if (ins.opcode != Opcode.INVOKE_VIRTUAL) return@firstOrNull false
        val ref = ins.getReference<MethodReference>() ?: return@firstOrNull false
        ref.returnType == "V" &&
            ref.parameterTypes.map { it.toString() } == listOf(
                "Ljava/lang/CharSequence;",
                "Ljava/lang/CharSequence;",
                "I"
            )
    } ?: return

    val callIns = method.getInstruction<FiveRegisterInstruction>(mountTextIndex)
    val truncReg = callIns.registerE
    val maxLinesReg = callIns.registerF

    if (truncReg < 16 && maxLinesReg < 16) {
        method.addInstructionsAtControlFlowLabel(
            mountTextIndex,
            """
                invoke-static { v$maxLinesReg, v$truncReg }, $EXTENSION_CLASS->overrideMaxLinesForMount(ILjava/lang/CharSequence;)I
                move-result v$maxLinesReg
            """
        )
    }
}

private fun patchExpandableTextComponent() {
    val match = ExpandableTextComponentInitialStateFingerprint.matchOrNull() ?: return
    val method = match.method
    val sgetIndex = match.instructionMatches.first().index
    val reg = method.getInstruction<OneRegisterInstruction>(sgetIndex).registerA

    if (reg < 16) {
        method.addInstructions(
            sgetIndex + 1,
            """
                invoke-static { v$reg }, $EXTENSION_CLASS->overrideInitialExpandedState(Ljava/lang/Boolean;)Ljava/lang/Boolean;
                move-result-object v$reg
            """
        )
    }
}

private fun patchYouTubeTextView() {
    val match = YouTubeTextViewTruncateRunFingerprint.matchOrNull() ?: return
    val method = match.method
    val removeIndex = match.instructionMatches.first().index
    val tmpReg = method.getInstruction<FiveRegisterInstruction>(removeIndex).registerC

    val viewIgetIndex = (removeIndex - 1 downTo 0).firstOrNull { index ->
        val ins = method.getInstruction(index)
        ins.opcode == Opcode.IGET_OBJECT &&
            ins.getReference<FieldReference>()?.type == "Lcom/google/android/libraries/youtube/common/ui/YouTubeTextView;"
    } ?: return
    val viewReg = method.getInstruction<TwoRegisterInstruction>(viewIgetIndex).registerA

    val truncField = match.classDef.fields.firstOrNull { it.type == "Landroid/text/SpannableString;" } ?: return

    if (tmpReg < 16 && viewReg < 16) {
        method.addInstructions(
            removeIndex + 1,
            """
                move-object/from16 v$tmpReg, p0
                iget-object v$tmpReg, v$tmpReg, $truncField
                invoke-static { v$viewReg, v$tmpReg }, $EXTENSION_CLASS->expandYouTubeTextView(Landroid/widget/TextView;Ljava/lang/CharSequence;)Z
                move-result v$tmpReg
                if-eqz v$tmpReg, :morphe_expand_read_more_continue
                return-void
                :morphe_expand_read_more_continue
                nop
            """
        )
    }
}

private fun patchMultiplatformParagraph() {
    val layoutMatch = MultiplatformTextLayoutFingerprint.matchOrNull() ?: return
    val hasTruncAltMatch = ParagraphHasTruncatedAltFingerprint.matchOrNull() ?: return
    val method = layoutMatch.method

    val callIndex = (method.instructions.lastIndex downTo 0).firstOrNull { index ->
        val ins = method.getInstruction(index)
        if (ins.opcode != Opcode.INVOKE_DIRECT_RANGE) return@firstOrNull false
        val params = ins.getReference<MethodReference>()?.parameterTypes?.map { it.toString() }
            ?: return@firstOrNull false
        params.size >= 2 &&
            params[0] == "Lcom/google/android/libraries/multiplatform/elements/text/experimental/Paragraph;" &&
            params[1] == "I"
    } ?: return

    val rangeIns = method.getInstruction<RegisterRangeInstruction>(callIndex)
    val paragraphReg = rangeIns.startRegister + 1
    val maxLinesReg = rangeIns.startRegister + 2
    val tmpReg = method.findFreeRegister(callIndex, paragraphReg, maxLinesReg)

    if (paragraphReg < 16 && maxLinesReg < 16 && tmpReg < 16) {
        method.addInstructionsAtControlFlowLabel(
            callIndex,
            """
                invoke-virtual { v$paragraphReg }, ${hasTruncAltMatch.method}
                move-result v$tmpReg
                invoke-static { v$maxLinesReg, v$tmpReg }, $EXTENSION_CLASS->overrideMaxLinesIfFlagged(IZ)I
                move-result v$maxLinesReg
            """
        )
    }
}

@Suppress("unused")
val expandReadMorePatch = patch(
    name = "Expand Read More",
    description = "Shows truncated text hidden under \"Read more\" / \"...more\" immediately and in full " +
        "across comments, posts, descriptions, and expandable text blocks. " +
        "Apply together with the official Morphe patches.",
    default = true
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)

    extendWith("extensions/extension.mpe")

    execute {
        appendAddOnPreferences(PREFERENCES)

        patchTextComponent()
        TextViewComponentOnMeasureFingerprint.matchOrNull()?.let(::patchTextViewComponentLayout)
        TextViewComponentOnBoundsDefinedFingerprint.matchOrNull()?.let(::patchTextViewComponentLayout)
        patchTextViewComponentMount()
        patchExpandableTextComponent()
        patchYouTubeTextView()
        patchMultiplatformParagraph()
    }
}
