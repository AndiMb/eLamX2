@echo off
rem eLamX im Batchmodus starten und auf das Ende warten.
rem elamx64.exe ist ein Fensterprogramm: An der Eingabeaufforderung kommt die
rem Kontrolle sonst sofort zurueck, das Ergebnis fehlt dann noch.
rem Aufruf: elamx-batch -i"INPUT.elamx" -o"OUTPUT.txt"
"%~dp0elamx64.exe" -J-Dnetbeans.logger.console=false --nosplash --nogui -J-Djava.awt.headless=true %*
exit /b %errorlevel%
