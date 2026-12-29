@echo off
rem Wgrywa strone na Cloudflare. Wystarczy kliknac dwa razy.
cd /d "%~dp0"
call npx --yes wrangler@4 deploy
pause
