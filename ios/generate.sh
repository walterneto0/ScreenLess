#!/bin/sh
# Makes the texts and the Xcode project. Needs python3 and xcodegen (brew install xcodegen).
set -e
cd "$(dirname "$0")"
python3 Tools/strings.py
xcodegen generate
