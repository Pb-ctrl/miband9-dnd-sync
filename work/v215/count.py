from pathlib import Path
import re
for i in 'qrstu':
 p=Path('module/smali/'+i+'.smali')
 s,n=re.subn(r'(\.method public final intercept[^\n]*\n    .locals \d+)',r'\1\n    invoke-static {}, Llocal/dnd/Probe;->hit()V',p.read_text('utf8'))
 assert n==1
 if i=='r':s=s.replace('iget-byte v0, p0, Lr;->a:B','iget-byte v0, p0, Lr;->a:B\n    invoke-static {v0}, Llocal/dnd/Probe;->gate(I)V')
 p.write_text(s,'utf8')

