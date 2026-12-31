package io.github.libxposed.api;
public interface XposedInterface {
 interface Chain { Object proceed() throws Throwable; Object getArg(int n); }
 interface Hooker { Object intercept(Chain c) throws Throwable; }
 interface HookBuilder { HookHandle intercept(Hooker h); }
 interface HookHandle {}
}
