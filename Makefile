# Makefile Nangor Blast
# Target: make build | make run | make run-gui | make clean

SRC_DIR := src
OUT_DIR := bin
LIB_DIR := lib
MAIN    := nangorblast.Main
JAVAC   := javac
JAVA    := java
JFLAGS  := --release 17 -encoding UTF-8
# JLine memakai akses native untuk raw mode terminal. Flag ini mencegah peringatan "restricted method" di JDK baru.
JVMFLAGS := --enable-native-access=ALL-UNNAMED

# Cari semua file .java secara rekursif tanpa perintah shell, supaya sama di Windows dan Linux.
rwildcard = $(foreach d,$(wildcard $(1:=/*)),$(call rwildcard,$d,$2) $(filter $(subst *,%,$2),$d))
SOURCES := $(call rwildcard,$(SRC_DIR),*.java)
JARS    := $(wildcard $(LIB_DIR)/*.jar)

# Windows memakai ';' sebagai pemisah classpath, Linux dan macOS memakai ':'.
# Di Windows shell dipaksa ke cmd.exe supaya perintah clean sama, baik make dijalankan dari
# PowerShell, cmd, maupun Git Bash.
ifeq ($(OS),Windows_NT)
  SHELL    := cmd.exe
  CP_SEP   := ;
  RM_DIR    = if exist $(1) rmdir /s /q $(1)
else
  CP_SEP   := :
  RM_DIR    = rm -rf $(1)
endif

empty :=
space := $(empty) $(empty)
LIB_CP := $(subst $(space),$(CP_SEP),$(strip $(JARS)))
CP     := $(OUT_DIR)$(CP_SEP)$(LIB_CP)

.PHONY: all build run run-gui clean

all: build

# javac -d membuat folder bin/ sendiri kalau belum ada.
build:
	$(JAVAC) $(JFLAGS) -cp "$(LIB_CP)" -d $(OUT_DIR) $(SOURCES)

run: build
	$(JAVA) $(JVMFLAGS) -cp "$(CP)" $(MAIN)

run-gui: build
	$(JAVA) $(JVMFLAGS) -cp "$(CP)" $(MAIN) --gui

clean:
	$(call RM_DIR,$(OUT_DIR))
