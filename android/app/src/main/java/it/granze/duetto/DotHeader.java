package it.granze.duetto;

import android.view.accessibility.AccessibilityNodeInfo;

/** Begin at the unique Dot phone control. Never search the transcript for names. */
final class DotHeader {
    private static boolean valid(AccessibilityNodeInfo node){
        return node!=null && node.getPackageName()!=null && Profiles.CHAT.contentEquals(node.getPackageName())
                && !node.isEditable() && !node.isPassword() && !node.isScrollable() && node.isVisibleToUser();
    }
    // The title control is adjacent to the toolbar that contains the phone and avatar.
    static String name(AccessibilityNodeInfo button){
        AccessibilityNodeInfo branch=AccessibilityNodeInfo.obtain(button);
        try {
            for(int i=0;i<7 && valid(branch);i++){
                AccessibilityNodeInfo parent=branch.getParent();
                if(parent==null)break;
                try {
                    if(i>=3 && valid(parent) && parent.getChildCount()==2 && branch.getChildCount()==2){
                        AccessibilityNodeInfo toolbar=parent.getChild(1);
                        if(toolbar!=null)try{
                            if(toolbar.equals(branch)){
                                AccessibilityNodeInfo title=parent.getChild(0);
                                if(title!=null)try{
                                    String result=title(title,0);
                                    if(result!=null)return result;
                                }finally{title.recycle();}
                            }
                        }finally{toolbar.recycle();}
                    }
                }finally{branch.recycle();branch=parent;}
            }
        }finally{branch.recycle();}
        return null;
    }
    private static String title(AccessibilityNodeInfo node,int depth){
        if(depth>3 || !valid(node))return null;
        if(!node.isClickable()){
            if(node.getChildCount()!=1)return null;
            AccessibilityNodeInfo child=node.getChild(0);
            if(child==null)return null;
            try{return title(child,depth+1);}finally{child.recycle();}
        }
        if(node.getChildCount()!=2)return null;
        AccessibilityNodeInfo role=node.getChild(1);
        if(role==null)return null;
        try{
            if(!"android.widget.Button".equals(String.valueOf(role.getClassName())))return null;
        }finally{role.recycle();}
        AccessibilityNodeInfo text=node.getChild(0);
        if(text==null)return null;
        try {
            for(int i=0;i<4 && valid(text);i++){
                if(text.isClickable())return null;
                if(text.getChildCount()==0 && "android.widget.TextView".equals(String.valueOf(text.getClassName())))
                    return Choice.dotName(text.getText());
                if(text.getChildCount()!=1)return null;
                AccessibilityNodeInfo next=text.getChild(0);
                if(next==null)return null;
                text.recycle();text=next;
            }
        }finally{text.recycle();}
        return null;
    }
}
