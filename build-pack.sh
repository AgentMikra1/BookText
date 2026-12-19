#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/resourcepack"
mkdir -p ../target
rm -f ../target/BookText-ResourcePack.zip
zip -qr ../target/BookText-ResourcePack.zip pack.mcmeta assets licenses
sha1sum ../target/BookText-ResourcePack.zip
