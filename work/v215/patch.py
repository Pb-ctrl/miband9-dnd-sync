from pathlib import Path
def edit(f,a,b):
 p=Path('module')/f
 s=p.read_text('utf8');assert a in s,a
 p.write_text(s.replace(a,b,1),'utf8')
edit('AndroidManifest.xml','package="top.anjao2024.xp2fuckmi"','package="local.dnd.k80"')
edit('AndroidManifest.xml','<application ','<permission android:name="local.dnd.k80.CHECK" android:protectionLevel="signature"/><uses-permission android:name="local.dnd.k80.CHECK"/><application ')
edit('AndroidManifest.xml','top.anjao2024.xp2fuckmi.XposedService','local.dnd.k80.XposedService')
edit('res/values/strings.xml','小米手环勿扰同步恢复','手环勿扰·实测版')
edit('apktool.yml','versionName: 2.0','versionName: 2.0.1-local')
x='smali/x.smali'
a='.method public final b(Ljava/lang/String;Ljava/lang/Throwable;)V\n    .locals 2'
edit(x,a,a+'\n    invoke-static {}, Llocal/dnd/Probe;->failure()V')
a='    :try_end_8\n    .catchall {:try_start_8 .. :try_end_8} :catchall_4'
edit(x,a,'    iget-object v0, p0, Lx;->b:Ljava/lang/String;\n    invoke-static {v0}, Llocal/dnd/Probe;->ready(Ljava/lang/String;)V\n'+a)
cl='Ltop/anjao2024/xp2fuckmi/MainActivity;'
f='smali/'+cl[1:-1]+'.smali'
a='.method private final renderFramework()V\n    .locals 10'
edit(f,a,a+'''
    iget-object v0, p0, '''+cl+'''->statusText:Landroid/widget/TextView;
    iget-object v1, p0, '''+cl+'''->statusDesc:Landroid/widget/TextView;
    iget-object v2, p0, '''+cl+'''->statusIcon:Landroid/widget/TextView;
    iget-object v3, p0, '''+cl+'''->service:La0;
    invoke-static {v0,v1,v2,v3}, Llocal/dnd/Probe;->check(Landroid/widget/TextView;Landroid/widget/TextView;Landroid/widget/TextView;Ljava/lang/Object;)V
    return-void
.end method

.method private final oldFramework()V
    .locals 10''')
edit('AndroidManifest.xml','top.anjao2024.xp2fuckmi.LauncherActivityAlias','local.dnd.k80.LauncherActivityAlias')
