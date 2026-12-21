package me.zed_0xff.zombie_buddy;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface Patch {
    String className();
    String methodName();
    @Retention(RetentionPolicy.RUNTIME) @interface OnEnter {}
    @Retention(RetentionPolicy.RUNTIME) @interface This {}
}
