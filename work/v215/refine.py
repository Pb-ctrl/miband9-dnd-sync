from pathlib import Path
p=Path('module/smali/r.smali')
p.write_text(p.read_text('utf8').replace('    invoke-static {v0}, Llocal/dnd/Probe;->gate(I)V',''),'utf8')
p=Path('module/smali/x.smali')
s=p.read_text('utf8')
i=s.index('.method public final j(')
s=s[:i]+s[i:].replace('    return p0','    invoke-static {p0}, Llocal/dnd/Probe;->gate(I)V\n    return p0',2)
p.write_text(s,'utf8')

