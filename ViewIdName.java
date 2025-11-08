package vtion.apps.instagram;

public enum ViewIdName {
    SECONDARY_LABEL_ID("com.instagram.android:id/secondary_label"),
    ROW_FEED_PHOTO_PROFILE_NAME("com.instagram.android:id/row_feed_photo_profile_name"),
    ROW_FEED_COMMENT_TEXTVIEW_LAYOUT_ID("com.instagram.android:id/row_feed_comment_textview_layout"),
    clips_video_container("com.instagram.android:id/clips_video_container"),
    clips_sponsored_label("com.instagram.android:id/clips_sponsored_label"),
    clips_author_username("com.instagram.android:id/clips_author_username"),
    videoTitle("com.viewlift.hoichoi:id/videoTitle"),
    clips_caption_component("com.instagram.android:id/clips_caption_component");
    private final String viewId;
    ViewIdName(String viewId) {
        this.viewId = viewId;
    }
    public String getViewId() {
        return viewId;
    }
}

