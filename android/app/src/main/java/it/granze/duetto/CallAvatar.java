package it.granze.duetto;

import java.util.function.BiPredicate;

/** Bound to one outgoing call. The thumbnail worker writes, the two call views read. */
final class CallAvatar<T> {
    private final long serial;
    private final String name;
    private volatile T saved;
    private T first;

    CallAvatar(long serial,String name){
        this.serial=serial;
        this.name=name;
    }
    boolean matches(long user,String label){
        return Choice.sameAvatar(user,label,serial,name);
    }
    void preload(T image){saved=image;}
    T saved(){return saved;}

    // ChatGPT can post the default Dot as a real bitmap, even repeatedly.
    // Keep an existing thumbnail until a different picture arrives.
    boolean accept(T image,BiPredicate<T,T> same){
        if(saved==null)return true;
        if(first==null){
            if(!same.test(saved,image)){first=image;return false;}
        }else if(same.test(first,image))return false;
        first=null;
        saved=null;
        return true;
    }
}
