package vtion.apps.instagram;

import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.annotation.RequiresApi;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vtion.sdk.ContextSdk;
import vtion.util.constants.PackageList;
import vtion.util.constants.Validation;
import vtion.util.constants.ValueConstants;
import vtion.util.constants.WidgetClass;





public class Instagram {

    private final Set<String> loggedDescriptions = new HashSet<>();
    private final Set<String> loggedDescriptionsAnd = new HashSet<>();
    private final Set<String> loggedDescriptionsPaid = new HashSet<>();
    private final Set<String> loggedHandler = new HashSet<>();
    private final Set<String> loggedHandlerAnd = new HashSet<>();
    private final Set<String> loggedHandlerPaid = new HashSet<>();
    Set<String> loggedPairs = new HashSet<>();
    Set<String> loggedPairsAnd = new HashSet<>();
    Set<String> loggedPairsPaid = new HashSet<>();
    String profileHandler1 = null;
    String profileHandlerAnd = null;
    String profileHandlerPaid = null;
    String description1 = null;
    String description1And = null;
    String description1Paid = null;

    String profileHandlerReel = null;
    String description1Reel = null;
    Set<String> loggedPairsReel = new HashSet<>();
    private final Set<String> loggedHandlerReel = new HashSet<>();
    private final Set<String> loggedDescriptionsReel = new HashSet<>();

    private long lastScrollTime = 0;
    private static final long SCROLL_DEBOUNCE_TIME = 20000;




    private boolean reelsSponsored = false;
    private String adsTitleReels = "";
    private String previousAdsTitleReels = "";
    private final List<String> reelsList = new ArrayList<>();

    private Boolean capturePaidPartnershipData = false;

    private Boolean capturePaidPartnershipWithData = false;

    private String paidPartnershipWithString  = "";


    private Validation validation = new Validation();

    private String paidPartnershipName = "";

    private String paidPartnershipNameOld = "";






    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    public void instagramEvents(AccessibilityEvent node, EventType eventType, Context context) {
        if(!loggedHandler.isEmpty()){
            loggedHandler.clear();
        }
        if(!loggedDescriptions.isEmpty()){
            loggedDescriptions.clear();
        }
        if (node.getSource() == null) {
            return;
        }
        // Only process scroll event if the last scroll was more than 2 seconds ago
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastScrollTime > SCROLL_DEBOUNCE_TIME) {
            lastScrollTime = currentTime;
            loggedHandlerReel.clear();
            loggedDescriptionsReel.clear();
            loggedPairsReel.clear();
        }

        switch (eventType) {
            case EVENT_SPONSORED:
                extractAdsSponsored(node.getSource(), context);
                break;
            case EVENT_PAID_PARTNERSHIP_WITH_AND:
                extractPaidData(node.getSource(), context);
                break;
            case EVENT_AND:
                extractAndData(node.getSource(), context);
                break;
            case EVENT_INSTAGRAM_REEL:
                extractReelData(node.getSource(), context);
                break;

        }
    }

    @RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN_MR2)
    public void paidPartnershipNew(AccessibilityNodeInfo node, Context context) {
        if (node == null) {
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                Log.e("INSTAGRAM_RAW", " text : " + child.getText() + " ; id : " + child.getViewIdResourceName() + ", class : " + child.getClassName() + ", cd : " + child.getContentDescription() + ", getParent : " + child.getParent().getViewIdResourceName());

                try {
                    if (validation.isChildGetTextNull(child) && validation.compareGetViewIdResourceName(child,"com.instagram.android:id/clips_author_username",2))
                    {
                        paidPartnershipName = child.getText().toString();
                    }

                    if (capturePaidPartnershipData &&child.getContentDescription()!=null && !child.getContentDescription().toString().isEmpty() &&!child.getContentDescription().toString().startsWith("Follow"))
                    {
                        if (!child.getContentDescription().toString().equalsIgnoreCase("Like")
//                        ) {
                                && !paidPartnershipName.equalsIgnoreCase(paidPartnershipNameOld)) {

                            Log.e("testpaidPartnership1", paidPartnershipName + " - " + child.getContentDescription().toString());
                            if (capturePaidPartnershipWithData)
                            {
                                eventMapping(paidPartnershipName + " - "+paidPartnershipWithString+" ", child.getContentDescription().toString(), context);
                            }
                            else {
                                eventMapping(paidPartnershipName + " - Paid Partnership ", child.getContentDescription().toString(), context);
                            }
                            paidPartnershipNameOld = paidPartnershipName;
                        }
                        capturePaidPartnershipData = false;
                        capturePaidPartnershipWithData = false;
                    }

                    if (validation.compareGetParentGVIdRN(child, "com.instagram.android:id/clips_author_info_component", 2)) {
                        Log.d("ValidationCheck", "Parent GV ID match: true");

                        if (validation.compareGetClass(child, "android.view.ViewGroup", 2)) {
                            Log.d("ValidationCheck", "Class match: true");

                            if (child.getContentDescription()!=null && child.getContentDescription().toString().equalsIgnoreCase("Paid partnership")) {
                                Log.d("ValidationCheck", "Text match: true");
                                capturePaidPartnershipData = true;
                                // Your code here
                            } else {
                                Log.d("ValidationCheck", "Text match: false");
                            }

                            if (child.getContentDescription()!=null && child.getContentDescription().toString().contains("Paid partnership with")) {
                                Log.d("ValidationCheck", "Text match: true");
                                capturePaidPartnershipData = true;
                                capturePaidPartnershipWithData =true;
                                paidPartnershipWithString = child.getContentDescription().toString();

                                // Your code here
                            } else {
                                Log.d("ValidationCheck", "Text match: false");
                            }

                        } else {
                            Log.d("ValidationCheck", "Class match: false");
                        }

                    } else {
                        Log.d("ValidationCheck", "Parent GV ID match: false");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }


                paidPartnershipNew(child, context);
            }
        }
    }

    //For Paid PartnerShip  Event
    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractPaidData(AccessibilityNodeInfo node, Context context) {
        if (node == null) {
            return;
        }

        instaPaidEvent(node, context);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                extractPaidData(child, context);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void instaPaidEvent(AccessibilityNodeInfo child, Context context) {
        if (child.getViewIdResourceName() != null) {
            if (child.getViewIdResourceName().equals(ViewIdName.SECONDARY_LABEL_ID.getViewId())) {
                if (child.getContentDescription() != null) {
                    //  Log.e("handlerPaid", "11 "+child.getContentDescription().toString());
                    if (child.getContentDescription().toString().contains("Paid partnership")) {
                        //  Log.e("handlerPaid", "12 "+child.getContentDescription().toString());
                        if (child.getClassName().toString().equals(ClassName.VIEWGROUP.getClassName())) {
                            extractHandlerForPaid(child.getParent().getParent());
                            extractDescriptionForPaid(child.getParent().getParent().getParent().getParent(), context);
                            Log.e("dailyTask", "11 "+child.getParent().getParent().getParent().getParent().getClassName().toString());
                        } else {
                            extractHandlerForPaid(child.getParent());
                            extractDescriptionForPaid(child.getParent().getParent(), context);
                            //Log.e("dailyTask", "12 "+child.getParent().getParent().getParent().getClassName().toString());

                        }
                    }
                }
            }
        }
    }


    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractHandlerForPaid(AccessibilityNodeInfo child) {

        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getViewIdResourceName() != null &&
                        childChildren.getViewIdResourceName().equals(ViewIdName.ROW_FEED_PHOTO_PROFILE_NAME.getViewId())) {
                    String handler = childChildren.getText().toString();
                    //  Log.e("handlerPaid", "1 "+handler);
                    if (!handler.isEmpty() && !loggedHandlerPaid.contains(handler)) {
                        profileHandlerPaid = handler;
                        loggedHandlerPaid.add(handler);


                    }
                }
            }
        }


    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractDescriptionForPaid(AccessibilityNodeInfo child, Context context) {
        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getClassName().toString().equals(ClassName.VIEWGROUP.getClassName())) {
                    for (int j = 0; j < childChildren.getChildCount(); j++) {
                        AccessibilityNodeInfo childChildChildren = childChildren.getChild(j);
                        if (childChildChildren != null) {
                            if (childChildChildren.getClassName() != null && childChildChildren.getClassName().equals(ClassName.IGTEXTLAOUTVIEW.getClassName())) {
                                    Log.e("dailyTask", "13 "+childChildChildren.getClassName().toString());
                                String description = childChildChildren.getText().toString();
                                    Log.e("dailyTask", "14 "+description);
                                if (description.isEmpty()) {
                                    description = childChildChildren.getContentDescription().toString();
                                    Log.e("dailyTask", "15 "+description);
                                }
//                                if (!description.isEmpty()) {
//                                    if (!loggedDescriptionsPaid.contains(description)) {
//                                        loggedDescriptionsPaid.add(description);
//                                        description1Paid = description;
//                                    }
//                                }
                                if (!description.isEmpty() && description.startsWith(profileHandlerPaid.trim().split(" ")[0].trim().replaceAll("[^a-zA-Z]", ""))) {
                                    if (!loggedDescriptionsPaid.contains(description)) {
                                        loggedDescriptionsPaid.add(description);
                                        description1Paid = description;
                                    }
                                }
                            }

                        }

                    }
                }

            }
        }

        if (profileHandlerPaid != null && description1Paid != null) {
            String pairKey = profileHandlerPaid + ":" + description1Paid;
            if (!loggedPairsPaid.contains(pairKey)) {
                loggedPairsPaid.add(pairKey);
                eventMapping(profileHandlerPaid + " - Paid Partnership", description1Paid, context);
            }

            // Reset after pairing to avoid reusing the same data
            profileHandlerPaid = null;
            description1Paid = null;
        } else if (profileHandlerPaid != null && description1Paid == null) {
            String pairKey = profileHandlerPaid + ":" + description1Paid;
            if (!loggedPairsPaid.contains(pairKey)) {
                loggedPairsPaid.add(pairKey);
                eventMapping(profileHandlerPaid + " - Paid Partnership", description1Paid, context);
            }

            // Reset after pairing to avoid reusing the same data
            profileHandlerPaid = null;
            description1Paid = null;
        }

    }


    //For And Event
    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractAndData(AccessibilityNodeInfo node, Context context) {
        if (node == null) {
            return;
        }

        instaAndEvent(node, context);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                extractAndData(child, context);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void instaAndEvent(AccessibilityNodeInfo child, Context context) {
        if (child.getViewIdResourceName() != null) {
            if (child.getViewIdResourceName().equals(ViewIdName.ROW_FEED_PHOTO_PROFILE_NAME.getViewId())) {
                if (child.getText() != null) {
                    if (child.getText().toString().contains(" And ") || child.getText().toString().contains(" and ")) {
                        extractHandlerForAnd(child.getParent(), context);
                        if(child.getParent().getParent().getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescriptionForAnd(child.getParent().getParent().getParent(), context);
                        }
                        if(child.getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescriptionForAnd(child.getParent(), context);
                        }
                        if(child.getParent().getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescriptionForAnd(child.getParent().getParent(), context);
                        }
                        if(child.getParent().getParent().getParent().getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescriptionForAnd(child.getParent().getParent().getParent().getParent(), context);
                        }
                    }

                }

            }

        }

    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractHandlerForAnd(AccessibilityNodeInfo child, Context context) {

        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getViewIdResourceName() != null &&
                        childChildren.getViewIdResourceName()
                                .equals(ViewIdName.ROW_FEED_PHOTO_PROFILE_NAME.getViewId())) {
                    String handler = childChildren.getText().toString();
                    if (!handler.isEmpty() && !loggedHandlerAnd.contains(handler)) {
                        profileHandlerAnd = handler;
                        loggedHandlerAnd.add(handler);
                        eventMapping(profileHandlerAnd, description1And, context);
                    }
                }
            }

        }


    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractDescriptionForAnd(AccessibilityNodeInfo child, Context context) {

        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getClassName().toString().equals(ClassName.VIEWGROUP.getClassName())) {
                    for (int j = 0; j < childChildren.getChildCount(); j++) {
                        AccessibilityNodeInfo childChildChildren = childChildren.getChild(j);
                        if (childChildChildren != null) {
                            if (childChildChildren.getClassName() != null &&
                                    childChildChildren.getClassName().equals(ClassName.IGTEXTLAOUTVIEW.getClassName())) {
                                String description = childChildChildren.getText().toString();
                                if (description.isEmpty()) {
                                    description = childChildChildren.getContentDescription().toString();
                                }

                                if (!description.isEmpty()) {
                                    if (description.contains(profileHandlerAnd.split(" ")[0]) || description.contains(profileHandlerAnd.split(" ")[2])) {
                                        if (!loggedDescriptionsAnd.contains(description)) {
                                            loggedDescriptionsAnd.add(description);
                                            description1And = description;
                                        }
                                    }
                                }

                            }
                        }
                    }
                }
            }
        }

        if (profileHandlerAnd != null && description1And != null) {
            String pairKey = profileHandlerAnd + ":" + description1And;
            if (!loggedPairsAnd.contains(pairKey)) {
                loggedPairsAnd.add(pairKey);
                eventMapping(profileHandlerAnd, description1And, context);
            }
            profileHandlerAnd = null;
            description1And = null;
        }
    }

    //For sponsored event
    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractAdsSponsored(AccessibilityNodeInfo node, Context context) {
        if (node == null) {
            return;
        }

        instaSponsoredEvent(node, context);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                Log.e("InstagramROW#", " text : " + child.getText() + " ; id : " + child.getViewIdResourceName() + ", class : " + child.getClassName() + ", cd : " + child.getContentDescription() + ", getParent : " + child.getParent().getViewIdResourceName());

                extractAdsSponsored(child, context);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void instaSponsoredEvent(AccessibilityNodeInfo child, Context context) {
        if (child.getViewIdResourceName() != null) {
            if (child.getViewIdResourceName().equals(ViewIdName.SECONDARY_LABEL_ID.getViewId())) {
                if (child.getText() != null) {
                    if (child.getText().toString().contains("Sponsored")) {
                        extractHandler(child.getParent());
                        if(child.getParent().getParent().getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescription(child.getParent().getParent().getParent(), context);
                        }
                        if(child.getParent().getParent().getClassName().toString().equalsIgnoreCase("androidx.recyclerview.widget.RecyclerView")){
                            extractDescription(child.getParent().getParent(), context);
                        }
                    }
                }
            }

        }
    }


    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractHandler(AccessibilityNodeInfo child) {
        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getViewIdResourceName() != null &&
                        childChildren.getViewIdResourceName()
                                .equals(ViewIdName.ROW_FEED_PHOTO_PROFILE_NAME.getViewId())) {
                    String handler = childChildren.getText().toString();
                    if (!handler.isEmpty() && !loggedHandler.contains(handler)) {
                        profileHandler1 = handler;
                        loggedHandler.add(handler);
                    }
                }
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractDescription(AccessibilityNodeInfo child, Context context) {
        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getClassName().toString().equals(ClassName.LINEARLAYOUT.getClassName())) {
                    for (int j = 0; j < childChildren.getChildCount(); j++) {
                        AccessibilityNodeInfo childChildChildren = childChildren.getChild(j);
                        if (childChildChildren != null) {
                            if (childChildChildren.getViewIdResourceName() != null &&
                                    childChildChildren.getViewIdResourceName()
                                            .equals(ViewIdName.ROW_FEED_COMMENT_TEXTVIEW_LAYOUT_ID.getViewId())) {
                                String description = childChildChildren.getText().toString();
                                if (!description.isEmpty() && !loggedDescriptions.contains(description)) {
                                    loggedDescriptions.add(description);
                                    description1 = description;
                                }

                            }

                        }

                    }

                } else if (childChildren.getClassName().toString().equals(ClassName.FRAMELAYOUT.getClassName())) {
                    for (int j = 0; j < childChildren.getChildCount(); j++) {
                        AccessibilityNodeInfo childChildChildren = childChildren.getChild(j);
                        if (childChildChildren != null) {
                            if (childChildChildren.getClassName() != null &&
                                    childChildChildren.getClassName()
                                            .equals(ClassName.IGTEXTLAOUTVIEW.getClassName())) {
                                String description = childChildChildren.getText().toString();
                                if (!description.isEmpty() && !loggedDescriptions.contains(description)) {
                                    loggedDescriptions.add(description);
                                    description1 = description;
                                }

                            }

                        }

                    }

                }

            }
        }
        if (profileHandler1 != null && description1 != null) {
            String pairKey = profileHandler1 + ":" + description1;
            if (!loggedPairs.contains(pairKey)) {
                loggedPairs.add(pairKey);
                //Log.e("Event", "Sponsored" + "-" + profileHandler1 + "-" + description1);
                eventMapping("Sponsored " + profileHandler1, description1, context);
            }
            profileHandler1 = null;
            description1 = null;
        } else if (profileHandler1 != null && description1 == null) {
            String pairKey = profileHandler1 + ":" + description1;
            if (!loggedPairs.contains(pairKey)) {
                loggedPairs.add(pairKey);
                eventMapping("Sponsored " + profileHandler1, description1, context);
            }
            profileHandler1 = null;
            description1 = null;
        }
    }



    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractReelData(AccessibilityNodeInfo node, Context context) {
        if (node == null) {
            return;
        }

        instaReelEvent(node, context);

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                //    Log.e("INSTAGRAM##","REEL LOG- "+" ID- "+node.getViewIdResourceName()+" Class Name- "+node.getClassName()+" Text- "+node.getText().toString()+" Cd- "+node.getContentDescription().toString());

                extractReelData(child, context);
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void instaReelEvent(AccessibilityNodeInfo child, Context context) {
        if(Build.VERSION.SDK_INT > Build.VERSION_CODES.TIRAMISU) {
            if (child.getViewIdResourceName() != null) {
                if (child.getViewIdResourceName().equals(ViewIdName.clips_sponsored_label.getViewId())) {
                    if (child.getContentDescription() != null) {
                        if (child.getContentDescription().toString().contains("Sponsored")) {
                            extractHandlerForReel(child.getParent(), context);
                            extractDescriptionForReel(child.getParent().getParent(), context);
                        }
                    }
                }
            }
        }else{
            List<AccessibilityNodeInfo> nodes = child.findAccessibilityNodeInfosByViewId(ViewIdName.clips_video_container.getViewId());
            AccessibilityNodeInfo targetNode = nodes.get(0);
            if(targetNode.getContentDescription().toString().contains("Sponsored")){
                String text = targetNode.getContentDescription().toString();
                String[] words = text.split(" ");
                String handler = words[3].replaceAll("\\W", ""); // Removes non-word characters
                if (!handler.isEmpty() && !loggedHandlerReel.contains(handler)) {
                    profileHandlerReel = handler;
                    loggedHandlerReel.add(handler);
                    // eventMapping("REEl"+profileHandlerReel ,"", context);
                }

            }
        }

    }


    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractHandlerForReel(AccessibilityNodeInfo child,Context context) {
        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                extractHandlerForReel(childChildren,context);
                if (childChildren.getViewIdResourceName() != null &&
                        childChildren.getViewIdResourceName()
                                .equals(ViewIdName.clips_author_username.getViewId())) {
                    String handler = childChildren.getContentDescription().toString();
                    //   Log.e("INSTAGRAM##", "handlerReel"+ handler);
                    if (!handler.isEmpty() && !loggedHandlerReel.contains(handler)) {
                        profileHandlerReel = handler;
                        loggedHandlerReel.add(handler);
                        eventMapping(profileHandlerReel + "-ReelsSponsored", "", context);
                    }
                }
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    private void extractDescriptionForReel(AccessibilityNodeInfo child, Context context) {
        for (int i = 0; i < child.getChildCount(); i++) {
            AccessibilityNodeInfo childChildren = child.getChild(i);
            if (childChildren != null) {
                if (childChildren.getClassName() != null && childChildren.getViewIdResourceName() != null) {
                    if (childChildren.getClassName().toString().equals(ClassName.VIEWGROUP.getClassName()) &&
                            childChildren.getViewIdResourceName().equals(ViewIdName.clips_caption_component.getViewId())) {
                        String description = childChildren.getChild(0).getChild(0).getChild(0).getContentDescription().toString();
                        if (!description.isEmpty()) {
                            if (!loggedDescriptionsReel.contains(description)) {
                                loggedDescriptionsReel.add(description);
                                description1Reel = description;

                            }
                        }

                    }

                }
            }
        }

        if (profileHandlerReel != null && description1Reel != null) {
            String pairKey = profileHandlerReel + ":" + description1Reel;
            if (!loggedPairsReel.contains(pairKey)) {
                loggedPairsReel.add(pairKey);

                eventMapping(profileHandlerReel + " - Paid Partnership", description1Reel, context);
            }

            // Reset after pairing to avoid reusing the same data
            profileHandlerReel = null;
            description1Reel = null;
        }

    }


    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    @RequiresApi(api = Build.VERSION_CODES.ICE_CREAM_SANDWICH)
    public void reelsAppEvent(AccessibilityNodeInfo source, Context context) {
        for (int i = 0; i < source.getChildCount(); i++) {
            AccessibilityNodeInfo child = source.getChild(i);
            if (child != null) {

                if (child.getClassName() != null && (child.getClassName().equals(WidgetClass.viewGroup) || child.getClassName().equals(WidgetClass.button))) {
                    if (child.getContentDescription() != null && (child.getContentDescription().toString().trim().equalsIgnoreCase("Sponsored"))) {
                        reelsList.clear();
                        reelsSponsored = true;
                    }
                }

                if (reelsSponsored) {
                    if (child.getClassName() != null && (child.getClassName().equals(WidgetClass.viewGroup) || child.getClassName().equals(WidgetClass.button))) {
                        if (child.getViewIdResourceName() != null &&
                                (child.getViewIdResourceName().equalsIgnoreCase("com.instagram.android:id/clips_author_username"))) {
                            if (child.getContentDescription() != null &&
                                    !child.getContentDescription().toString().equals("Reels") &&
                                    !child.getContentDescription().toString().equals("Add a comment…") &&
                                    !child.getContentDescription().toString().equals("Reel. Swipe up to see more.") &&
                                    !child.getContentDescription().toString().equals("Like button. Double tap and hold to react.") &&
                                    !child.getContentDescription().toString().equals("Sponsored") &&
                                    !child.getContentDescription().toString().equals("Privacy Icon") &&
                                    !child.getContentDescription().toString().equals("Learn more") &&
                                    !child.getContentDescription().toString().equals("Watch more") &&
                                    !child.getContentDescription().toString().equals("Book now") &&
                                    !child.getContentDescription().toString().equals("Order now") &&
                                    !child.getContentDescription().toString().equals("Know more") &&
                                    !child.getContentDescription().toString().equals("Sign up") &&
                                    !child.getContentDescription().toString().equals("Apply now") &&
                                    !child.getContentDescription().toString().equals("Donate now") &&
                                    !child.getContentDescription().toString().equals("Download") &&
                                    !child.getContentDescription().toString().equals("Install now") &&
                                    !child.getContentDescription().toString().equals("Contact us") &&
                                    !child.getContentDescription().toString().equals("Chat on WhatsApp") &&
                                    !child.getContentDescription().toString().equals("Subscribe") &&
                                    !child.getContentDescription().toString().equals("Shop now") &&
                                    !child.getContentDescription().toString().contains("reactions")) {

                                String value = child.getContentDescription().toString();
                                if (!value.isEmpty() && !reelsList.contains(value)) {
                                    reelsList.add(value);

                                    if (!reelsList.get(0).equals(previousAdsTitleReels)) {
                                        adsTitleReels = reelsList.get(0);
                                        eventMapping(adsTitleReels + "-ReelsSponsored", "", context);
                                        previousAdsTitleReels = adsTitleReels;
                                        reelsSponsored = false;
                                    }
                                }
                            }
                        }
                    }
                }


                if (child.getClassName() != null && child.getClassName().equals(WidgetClass.imageView)) {
                    if (child.getViewIdResourceName() != null && (child.getViewIdResourceName().equalsIgnoreCase("com.instagram.android:id/like_button"))) {
                        if (child.getContentDescription() != null && (child.getContentDescription().toString().equals("Like") ||
                                child.getContentDescription().toString().equals("Learn more") ||
                                child.getContentDescription().toString().equals("Watch more") ||
                                child.getContentDescription().toString().equals("Book now") ||
                                child.getContentDescription().toString().equals("Order now") ||
                                child.getContentDescription().toString().equals("Know more") ||
                                child.getContentDescription().toString().equals("Sign up") ||
                                child.getContentDescription().toString().equals("Apply now") ||
                                child.getContentDescription().toString().equals("Donate now") ||
                                child.getContentDescription().toString().equals("Download") ||
                                child.getContentDescription().toString().equals("Install now") ||
                                child.getContentDescription().toString().equals("Contact us") ||
                                child.getContentDescription().toString().equals("Chat on WhatsApp") ||
                                child.getContentDescription().toString().equals("Subscribe") ||
                                child.getContentDescription().toString().equals("Privacy Icon") ||
                                child.getContentDescription().toString().equals("Shop now"))) {
                            reelsSponsored = false;
                        }
                    }
                }
            }
            reelsAppEvent(child, context);
        }
    }

    public void eventMapping(String adsTitle, String adsDetails, Context context) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("App", "Instagram");
        map.put(ValueConstants.AD, adsTitle);
        map.put("Detail", adsDetails);
        map.put("Package", PackageList.INSTAGRAM);
        ContextSdk.tagEventObj(ValueConstants.SOCIAL, map, context);
    }
}