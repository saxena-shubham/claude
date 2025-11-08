package vtion.apps.instagram;

public enum ClassName {
    LINEARLAYOUT("android.widget.LinearLayout"),
    IGTEXTLAOUTVIEW("com.instagram.ui.widget.textview.IgTextLayoutView"),
    VIEWGROUP("android.view.ViewGroup"),
    FRAMELAYOUT("android.widget.FrameLayout"),
    BUTTON("android.widget.Button"),
    TEXTVIEW("android.widget.TextView"),
    EDITTEXT("android.widget.EditText"),
    RECYCLERVIEW("androidx.recyclerview.widget.RecyclerView"),
    TextView("android.widget.TextView");

    private final String className;

    ClassName(String className) {
        this.className = className;
    }

    public String getClassName() {
        return className;
    }
}
