package app.vaas1k.morphe.extension.youtube;

import android.widget.TextView;

import app.morphe.extension.shared.settings.BooleanSetting;

/**
 * Expands truncated text hidden behind localized "Read more" / "...more" labels
 * immediately and in full without stripping content from the screen.
 */
@SuppressWarnings("unused")
public final class ExpandReadMore {
    private static final BooleanSetting ENABLED = new BooleanSetting("morphe_expand_read_more", true);
    private static final int MAX_TRUNCATION_LABEL_LENGTH = 64;

    private ExpandReadMore() {
    }

    /**
     * Distinguishes action labels like "Read more", "...more", "Читать дальше", "…ещё"
     * from plain ellipsis indicators ("…", "...", "") used on titles and chips.
     */
    private static boolean isReadMoreTruncation(CharSequence truncationText) {
        if (truncationText == null || !ENABLED.get()) {
            return false;
        }
        int length = truncationText.length();
        if (length == 0 || length > MAX_TRUNCATION_LABEL_LENGTH) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            if (Character.isLetter(truncationText.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /** Removes maxLines cap for Litho TextComponent / TextViewComponent measure & layout. */
    public static int overrideMaxLines(int maxLines, CharSequence truncationText) {
        if (maxLines > 0 && isReadMoreTruncation(truncationText)) {
            return Integer.MAX_VALUE;
        }
        return maxLines;
    }

    /** Passes maxLines <= 0 to TextViewComponent's onLayoutChange truncator so it skips truncation. */
    public static int overrideMaxLinesForMount(int maxLines, CharSequence truncationText) {
        if (maxLines > 0 && isReadMoreTruncation(truncationText)) {
            return 0;
        }
        return maxLines;
    }

    /** Clears the custom "Read more" ellipsis label on Litho Text components. */
    public static CharSequence overrideTruncationText(CharSequence truncationText) {
        if (isReadMoreTruncation(truncationText)) {
            return null;
        }
        return truncationText;
    }

    /** Starts Litho ExpandableTextComponent in its expanded state. */
    public static Boolean overrideInitialExpandedState(Boolean initialExpanded) {
        return ENABLED.get() ? Boolean.TRUE : initialExpanded;
    }

    /** Expands legacy YouTubeTextView blocks that have a "Read more" truncation suffix. */
    public static boolean expandYouTubeTextView(TextView view, CharSequence truncationText) {
        if (view != null && isReadMoreTruncation(truncationText)) {
            view.setMaxLines(Integer.MAX_VALUE);
            return true;
        }
        return false;
    }

    /** Removes line clamp for Multiplatform Elements Paragraph when truncated alt text is present. */
    public static int overrideMaxLinesIfFlagged(int maxLines, boolean hasTruncatedAlt) {
        if (maxLines > 0 && hasTruncatedAlt && ENABLED.get()) {
            return Integer.MAX_VALUE;
        }
        return maxLines;
    }
}
