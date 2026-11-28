# 不整包 keep：入口组件由 manifest 规则自动保留，其余交给 R8。
# 只保留堆栈可读性（崩溃排查需要）。
-keepattributes SourceFile,LineNumberTable
