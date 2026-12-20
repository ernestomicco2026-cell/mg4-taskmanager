#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Testi di MG4 Task Manager in 8 lingue (come MG4 Energia, MG4 Clima e il launcher MG4).

Ogni voce: chiave -> (it, en, es, de, pt, fr, tr, pl). L'italiano è la lingua di riserva (configurazione predefinita).
Uso: python3 tools/i18n.py   (poi sh build.sh per compilare)

Genera:
  res/strings.json                         testi per build_apk.py, che li mette in resources.arsc (una configurazione
                                           per lingua + quella predefinita in italiano);
  src/it/mg4/taskmanager/S.java            gli identificativi delle risorse (S.chiave), da usare con L.s(S.chiave).
Nessun testo per l'utente va scritto nel codice: lo controlla tools/controlla-testi.py.
"""
import json
import os
import sys

LANGS = ["it", "en", "es", "de", "pt", "fr", "tr", "pl"]
FIRST_ID = 0x7F030000   # tipo "string" = 3 (1 drawable, 2 xml): deve restare uguale a build_apk.py

S = {
    # ---- app e servizio di accessibilità (manifest)
    "app_name": ("Task Manager",) * 8,
    "a11y_label": (
        "Task Manager - tasto al volante", "Task Manager - steering-wheel button", "Task Manager - botón del volante",
        "Task Manager - Lenkradtaste", "Task Manager - botão do volante", "Task Manager - bouton au volant",
        "Task Manager - direksiyon tuşu", "Task Manager - przycisk na kierownicy"),
    "a11y_desc": (
        "Permette al Task Manager di vedere le app aperte, chiuderle premendo «Forza interruzione» e aprirsi con un tasto del volante. Non legge né invia i tuoi dati.",
        "Lets Task Manager see open apps, close them by tapping «Force stop» and open with a steering-wheel button. It doesn't read or send your data.",
        "Permite a Task Manager ver las apps abiertas, cerrarlas pulsando «Forzar detención» y abrirse con un botón del volante. No lee ni envía tus datos.",
        "Ermöglicht Task Manager, geöffnete Apps zu sehen, sie über „Beenden erzwingen“ zu schließen und sich mit einer Lenkradtaste zu öffnen. Liest oder sendet keine Daten.",
        "Permite que o Task Manager veja as apps abertas, as feche tocando em «Forçar paragem» e abra com um botão do volante. Não lê nem envia os teus dados.",
        "Permet à Task Manager de voir les apps ouvertes, de les fermer en appuyant sur « Forcer l'arrêt » et de s'ouvrir avec un bouton au volant. Ne lit ni n'envoie vos données.",
        "Task Manager'ın açık uygulamaları görmesini, «Durmaya zorla»ya basarak kapatmasını ve direksiyon tuşuyla açılmasını sağlar. Verilerini okumaz ve göndermez.",
        "Pozwala Task Managerowi widzieć otwarte aplikacje, zamykać je przyciskiem «Wymuś zatrzymanie» i otwierać się przyciskiem na kierownicy. Nie czyta ani nie wysyła Twoich danych."),

    # ---- schermata principale
    "b_refresh": ("Aggiorna", "Refresh", "Actualizar", "Aktualisieren", "Atualizar", "Actualiser", "Yenile", "Odśwież"),
    "b_close_all": ("Chiudi tutto", "Close all", "Cerrar todo", "Alle schließen", "Fechar tudo", "Tout fermer", "Tümünü kapat", "Zamknij wszystko"),
    "b_settings": ("Impostazioni", "Settings", "Ajustes", "Einstellungen", "Definições", "Réglages", "Ayarlar", "Ustawienia"),
    "b_close": ("Chiudi", "Close", "Cerrar", "Schließen", "Fechar", "Fermer", "Kapat", "Zamknij"),
    "b_close_window": ("Chiudi la schermata", "Close the screen", "Cerrar la pantalla", "Bildschirm schließen", "Fechar o ecrã", "Fermer l'écran", "Ekranı kapat", "Zamknij ekran"),
    "st_loading": ("Caricamento…", "Loading…", "Cargando…", "Wird geladen…", "A carregar…", "Chargement…", "Yükleniyor…", "Wczytywanie…"),
    "st_closing": ("Chiusura…", "Closing…", "Cerrando…", "Wird geschlossen…", "A fechar…", "Fermeture…", "Kapatılıyor…", "Zamykanie…"),
    "st_apps_one": ("1 app aperta", "1 app open", "1 app abierta", "1 App geöffnet", "1 app aberta", "1 app ouverte", "1 uygulama açık", "1 otwarta aplikacja"),
    "st_apps": ("%1$d app aperte", "%1$d apps open", "%1$d apps abiertas", "%1$d Apps geöffnet", "%1$d apps abertas", "%1$d apps ouvertes", "%1$d uygulama açık", "Otwarte aplikacje: %1$d"),
    "st_mode_system": ("%1$d MB · modalità sistema", "%1$d MB · system mode", "%1$d MB · modo sistema", "%1$d MB · Systemmodus", "%1$d MB · modo sistema", "%1$d Mo · mode système", "%1$d MB · sistem modu", "%1$d MB · tryb systemowy"),
    "st_mode_adb": ("%1$d MB · modalità completa (ADB)", "%1$d MB · full mode (ADB)", "%1$d MB · modo completo (ADB)", "%1$d MB · Vollmodus (ADB)", "%1$d MB · modo completo (ADB)", "%1$d Mo · mode complet (ADB)", "%1$d MB · tam mod (ADB)", "%1$d MB · tryb pełny (ADB)"),
    "st_mode_base": ("modalità base", "basic mode", "modo básico", "Basismodus", "modo básico", "mode de base", "temel mod", "tryb podstawowy"),
    "st_hidden": ("%1$d di sistema nascoste", "%1$d system hidden", "%1$d del sistema ocultas", "%1$d System-Apps ausgeblendet", "%1$d do sistema ocultas", "%1$d système masquées", "%1$d sistem gizli", "Ukryte systemowe: %1$d"),
    "st_adb_approve": (
        "Sullo schermo dell'auto conferma «Consentire il debug?» (spunta «Consenti sempre»)",
        "On the car screen tap «Allow debugging?» (check «Always allow»)",
        "En la pantalla del coche confirma «¿Permitir la depuración?» (marca «Permitir siempre»)",
        "Bestätige auf dem Fahrzeugbildschirm „Debugging zulassen?“ (aktiviere „Immer zulassen“)",
        "No ecrã do carro confirma «Permitir depuração?» (marca «Permitir sempre»)",
        "Sur l'écran de la voiture, confirmez « Autoriser le débogage ? » (cochez « Toujours autoriser »)",
        "Araç ekranında «Hata ayıklamaya izin verilsin mi?» sorusunu onayla («Her zaman izin ver»i işaretle)",
        "Na ekranie auta potwierdź «Zezwolić na debugowanie?» (zaznacz «Zawsze zezwalaj»)"),
    "l_empty": ("Nessuna app aperta", "No apps open", "Ninguna app abierta", "Keine Apps geöffnet", "Nenhuma app aberta", "Aucune app ouverte", "Açık uygulama yok", "Brak otwartych aplikacji"),
    "l_bg_header": (
        "Servizi in background (chiudili solo se sai cosa fanno)", "Background services (close only if you know what they do)",
        "Servicios en segundo plano (ciérralos solo si sabes lo que hacen)", "Hintergrunddienste (nur schließen, wenn du weißt, was sie tun)",
        "Serviços em segundo plano (fecha-os só se souberes o que fazem)", "Services en arrière-plan (fermez-les seulement si vous savez ce qu'ils font)",
        "Arka plan hizmetleri (yalnızca ne yaptıklarını biliyorsan kapat)", "Usługi w tle (zamykaj je tylko, jeśli wiesz, co robią)"),
    "l_hint": (
        "Tocca un'app per aprirla · tieni premuto per escluderla da «Chiudi tutto»", "Tap an app to open it · long-press to exclude it from «Close all»",
        "Toca una app para abrirla · mantenla pulsada para excluirla de «Cerrar todo»", "Tippe auf eine App, um sie zu öffnen · lange drücken, um sie von „Alle schließen“ auszunehmen",
        "Toca numa app para a abrir · mantém premido para a excluir de «Fechar tudo»", "Touchez une app pour l'ouvrir · appui long pour l'exclure de « Tout fermer »",
        "Açmak için bir uygulamaya dokun · «Tümünü kapat»tan hariç tutmak için basılı tut", "Dotknij aplikacji, aby ją otworzyć · przytrzymaj, aby wykluczyć ją z «Zamknij wszystko»"),
    "c_excluded": ("esclusa", "excluded", "excluida", "ausgenommen", "excluída", "exclue", "hariç", "wykluczona"),
    "c_system": ("sistema", "system", "sistema", "System", "sistema", "système", "sistem", "systemowa"),
    "c_foreground": ("In primo piano", "Foreground", "En primer plano", "Im Vordergrund", "Em primeiro plano", "Au premier plan", "Ön planda", "Na wierzchu"),
    "c_system_app": ("App di sistema", "System app", "App del sistema", "System-App", "App do sistema", "App système", "Sistem uygulaması", "Aplikacja systemowa"),
    "c_since_on": ("Aperta da questa accensione", "Open since power-on", "Abierta desde el encendido", "Seit dem Einschalten geöffnet", "Aberta desde que o carro ligou", "Ouverte depuis le démarrage", "Bu çalıştırmadan beri açık", "Otwarta od uruchomienia"),
    "c_procs": ("%1$d processi", "%1$d processes", "%1$d procesos", "%1$d Prozesse", "%1$d processos", "%1$d processus", "%1$d işlem", "Procesy: %1$d"),
    "c_mb": ("%1$d MB", "%1$d MB", "%1$d MB", "%1$d MB", "%1$d MB", "%1$d Mo", "%1$d MB", "%1$d MB"),
    "c_mb_pending": ("… MB", "… MB", "… MB", "… MB", "… MB", "… Mo", "… MB", "… MB"),
    "c_uninstall_descr": ("Disinstalla", "Uninstall", "Desinstalar", "Deinstallieren", "Desinstalar", "Désinstaller", "Kaldır", "Odinstaluj"),
    "t_closed_one": ("%1$s chiusa", "%1$s closed", "%1$s cerrada", "%1$s geschlossen", "%1$s fechada", "%1$s fermée", "%1$s kapatıldı", "Zamknięto: %1$s"),
    "t_closed_1": ("1 app chiusa", "1 app closed", "1 app cerrada", "1 App geschlossen", "1 app fechada", "1 app fermée", "1 uygulama kapatıldı", "Zamknięto 1 aplikację"),
    "t_closed_n": ("%1$d app chiuse", "%1$d apps closed", "%1$d apps cerradas", "%1$d Apps geschlossen", "%1$d apps fechadas", "%1$d apps fermées", "%1$d uygulama kapatıldı", "Zamknięte aplikacje: %1$d"),
    "t_nothing": ("Niente da chiudere", "Nothing to close", "Nada que cerrar", "Nichts zu schließen", "Nada para fechar", "Rien à fermer", "Kapatılacak bir şey yok", "Nie ma czego zamknąć"),
    "t_busy": ("Chiusura già in corso…", "Already closing…", "Ya se están cerrando…", "Wird bereits geschlossen…", "Já a fechar…", "Fermeture déjà en cours…", "Zaten kapatılıyor…", "Zamykanie już trwa…"),
    "t_bg_only": (
        "Chiuse solo in background: attiva l'accessibilità per chiuderle del tutto", "Closed in background only: enable accessibility to close them fully",
        "Cerradas solo en segundo plano: activa la accesibilidad para cerrarlas del todo", "Nur im Hintergrund geschlossen: Aktiviere die Bedienungshilfe, um sie ganz zu schließen",
        "Fechadas só em segundo plano: ativa a acessibilidade para as fechar por completo", "Fermées seulement en arrière-plan : activez l'accessibilité pour les fermer complètement",
        "Yalnızca arka planda kapatıldı: tamamen kapatmak için erişilebilirliği aç", "Zamknięte tylko w tle: włącz ułatwienia dostępu, aby zamknąć je całkowicie"),
    "t_no_screen": ("Questa app non ha una schermata da aprire", "This app has no screen to open", "Esta app no tiene una pantalla que abrir", "Diese App hat keinen Bildschirm zum Öffnen", "Esta app não tem um ecrã para abrir", "Cette app n'a pas d'écran à ouvrir", "Bu uygulamanın açılacak bir ekranı yok", "Ta aplikacja nie ma ekranu do otwarcia"),
    "t_cant_open": ("Impossibile aprire l'app", "Couldn't open the app", "No se puede abrir la app", "App konnte nicht geöffnet werden", "Não foi possível abrir a app", "Impossible d'ouvrir l'app", "Uygulama açılamadı", "Nie udało się otworzyć aplikacji"),
    "t_excluded_on": ("%1$s esclusa: «Chiudi tutto» la salterà", "%1$s excluded: «Close all» will skip it", "%1$s excluida: «Cerrar todo» la omitirá", "%1$s ausgenommen: „Alle schließen“ überspringt sie", "%1$s excluída: «Fechar tudo» vai ignorá-la", "%1$s exclue : « Tout fermer » l'ignorera", "%1$s hariç tutuldu: «Tümünü kapat» onu atlayacak", "%1$s wykluczona: «Zamknij wszystko» ją pominie"),
    "t_excluded_off": ("%1$s non è più esclusa", "%1$s is no longer excluded", "%1$s ya no está excluida", "%1$s ist nicht mehr ausgenommen", "%1$s já não está excluída", "%1$s n'est plus exclue", "%1$s artık hariç değil", "%1$s nie jest już wykluczona"),
    "t_protected": (
        "%1$s serve all'auto: non si chiude e non si disinstalla", "%1$s is needed by the car: it can't be closed or uninstalled",
        "%1$s es necesaria para el coche: no se cierra ni se desinstala", "%1$s wird vom Fahrzeug gebraucht: wird nicht geschlossen oder deinstalliert",
        "%1$s é necessária ao carro: não se fecha nem se desinstala", "%1$s est nécessaire à la voiture : elle ne se ferme pas et ne se désinstalle pas",
        "%1$s araç için gerekli: kapatılamaz ve kaldırılamaz", "%1$s jest potrzebna autu: nie można jej zamknąć ani odinstalować"),

    # ---- scheda «Completa la configurazione» (modalità base)
    "su_title": ("Completa la configurazione", "Finish setup", "Completa la configuración", "Einrichtung abschließen", "Conclui a configuração", "Terminer la configuration", "Kurulumu tamamla", "Dokończ konfigurację"),
    "su_a11y": (
        "• Accessibilità: attiva «Task Manager» per vedere le app aperte e chiuderle davvero (l'app preme da sola «Forza interruzione»).",
        "• Accessibility: enable «Task Manager» to see open apps and really close them (the app taps «Force stop» by itself).",
        "• Accesibilidad: activa «Task Manager» para ver las apps abiertas y cerrarlas de verdad (la app pulsa sola «Forzar detención»).",
        "• Bedienungshilfen: Aktiviere „Task Manager“, um geöffnete Apps zu sehen und wirklich zu schließen (die App tippt selbst auf „Beenden erzwingen“).",
        "• Acessibilidade: ativa «Task Manager» para veres as apps abertas e as fechares de verdade (a app toca sozinha em «Forçar paragem»).",
        "• Accessibilité : activez « Task Manager » pour voir les apps ouvertes et les fermer vraiment (l'app appuie elle-même sur « Forcer l'arrêt »).",
        "• Erişilebilirlik: açık uygulamaları görmek ve gerçekten kapatmak için «Task Manager»ı aç (uygulama «Durmaya zorla»ya kendisi basar).",
        "• Ułatwienia dostępu: włącz «Task Manager», aby widzieć otwarte aplikacje i naprawdę je zamykać (aplikacja sama naciśnie «Wymuś zatrzymanie»)."),
    "su_usage": (
        "• Accesso ai dati di utilizzo: consenti a «Task Manager» di vedere quali app hai usato.", "• Usage access: allow «Task Manager» to see which apps you used.",
        "• Acceso a datos de uso: permite a «Task Manager» ver qué apps has usado.", "• Zugriff auf Nutzungsdaten: Erlaube „Task Manager“ zu sehen, welche Apps du benutzt hast.",
        "• Acesso aos dados de utilização: permite que o «Task Manager» veja que apps usaste.", "• Accès aux données d'utilisation : autorisez « Task Manager » à voir les apps utilisées.",
        "• Kullanım erişimi: «Task Manager»ın hangi uygulamaları kullandığını görmesine izin ver.", "• Dostęp do danych o użyciu: pozwól «Task Manager» zobaczyć, których aplikacji używałeś."),
    "su_locked": (
        "• Se le impostazioni dell'auto non permettono di attivarla (SWI68 R67, R71, R73): %1$s", "• If the car settings don't let you enable it (SWI68 R67, R71, R73): %1$s",
        "• Si los ajustes del coche no permiten activarla (SWI68 R67, R71, R73): %1$s", "• Wenn die Fahrzeugeinstellungen das Aktivieren nicht erlauben (SWI68 R67, R71, R73): %1$s",
        "• Se as definições do carro não deixam ativá-la (SWI68 R67, R71, R73): %1$s", "• Si les paramètres de la voiture ne permettent pas de l'activer (SWI68 R67, R71, R73) : %1$s",
        "• Araç ayarları açmana izin vermiyorsa (SWI68 R67, R71, R73): %1$s", "• Jeśli ustawienia auta nie pozwalają jej włączyć (SWI68 R67, R71, R73): %1$s"),
    "su_without": (
        "Senza questi permessi può chiudere solo le app in background.", "Without these permissions it can only close background apps.",
        "Sin estos permisos solo puede cerrar las apps en segundo plano.", "Ohne diese Berechtigungen können nur Hintergrund-Apps geschlossen werden.",
        "Sem estas permissões só consegue fechar as apps em segundo plano.", "Sans ces autorisations, seules les apps en arrière-plan peuvent être fermées.",
        "Bu izinler olmadan yalnızca arka plandaki uygulamaları kapatabilir.", "Bez tych uprawnień może zamykać tylko aplikacje w tle."),
    "b_enable_a11y": ("Attiva accessibilità", "Enable accessibility", "Activar accesibilidad", "Bedienungshilfe aktivieren", "Ativar acessibilidade", "Activer l'accessibilité", "Erişilebilirliği aç", "Włącz ułatwienia dostępu"),
    "b_allow_usage": ("Consenti utilizzo", "Allow usage access", "Permitir acceso de uso", "Nutzungszugriff erlauben", "Permitir acesso de utilização", "Autoriser l'accès", "Kullanım erişimine izin ver", "Zezwól na dostęp"),
    "t_find_usage": (
        "Cerca «Accesso dati di utilizzo» nelle impostazioni dell'auto", "Find «Usage data access» in the car settings",
        "Busca «Acceso a datos de uso» en los ajustes del coche", "Suche „Zugriff auf Nutzungsdaten“ in den Fahrzeugeinstellungen",
        "Procura «Acesso aos dados de utilização» nas definições do carro", "Cherchez « Accès aux données d'utilisation » dans les paramètres de la voiture",
        "Araç ayarlarında «Kullanım verisi erişimi»ni bul", "Znajdź «Dostęp do danych o użyciu» w ustawieniach auta"),
    "a11y_on": ("Accessibilità attivata", "Accessibility enabled", "Accesibilidad activada", "Bedienungshilfe aktiviert", "Acessibilidade ativada", "Accessibilité activée", "Erişilebilirlik açıldı", "Ułatwienia dostępu włączone"),
    "a11y_fail": ("Impossibile attivare l'accessibilità", "Couldn't enable accessibility", "No se ha podido activar la accesibilidad", "Bedienungshilfe konnte nicht aktiviert werden", "Não foi possível ativar a acessibilidade", "Impossible d'activer l'accessibilité", "Erişilebilirlik açılamadı", "Nie udało się włączyć ułatwień dostępu"),
    "a11y_use_system": (
        "su questo software installa l'edizione di sistema (MG4-TaskManager-system.apk).", "on this software install the system edition (MG4-TaskManager-system.apk).",
        "en este software instala la edición de sistema (MG4-TaskManager-system.apk).", "installiere auf dieser Software die System-Edition (MG4-TaskManager-system.apk).",
        "neste software instala a edição de sistema (MG4-TaskManager-system.apk).", "sur ce logiciel, installez l'édition système (MG4-TaskManager-system.apk).",
        "bu yazılımda sistem sürümünü kur (MG4-TaskManager-system.apk).", "na tym oprogramowaniu zainstaluj wersję systemową (MG4-TaskManager-system.apk)."),
    "a11y_menu_locked": (
        "Il menu Accessibilità dell'auto non è raggiungibile e ADB non è attivo: %1$s", "The car's Accessibility menu can't be reached and ADB isn't active: %1$s",
        "El menú Accesibilidad del coche no es accesible y ADB no está activo: %1$s", "Das Bedienungshilfen-Menü des Fahrzeugs ist nicht erreichbar und ADB ist nicht aktiv: %1$s",
        "O menu Acessibilidade do carro não está acessível e o ADB não está ativo: %1$s", "Le menu Accessibilité de la voiture n'est pas accessible et ADB n'est pas actif : %1$s",
        "Aracın Erişilebilirlik menüsüne ulaşılamıyor ve ADB etkin değil: %1$s", "Menu ułatwień dostępu w aucie jest niedostępne, a ADB nie jest włączone: %1$s"),
    "b_ok": ("OK", "OK", "OK", "OK", "OK", "OK", "Tamam", "OK"),
    "b_cancel": ("Annulla", "Cancel", "Cancelar", "Abbrechen", "Cancelar", "Annuler", "İptal", "Anuluj"),

    # ---- disinstallazione
    "u_none_mine": ("Nessuna app installata da te", "No apps installed by you", "Ninguna app instalada por ti", "Keine selbst installierten Apps", "Nenhuma app instalada por ti", "Aucune app installée par vous", "Senin yüklediğin uygulama yok", "Brak aplikacji zainstalowanych przez Ciebie"),
    "q_uninstall": ("Disinstallare «%1$s»?", "Uninstall «%1$s»?", "¿Desinstalar «%1$s»?", "„%1$s“ deinstallieren?", "Desinstalar «%1$s»?", "Désinstaller « %1$s » ?", "«%1$s» kaldırılsın mı?", "Odinstalować «%1$s»?"),
    "q_uninstall_msg": (
        "L'app e i suoi dati verranno rimossi dall'auto.", "The app and its data will be removed from the car.",
        "La app y sus datos se eliminarán del coche.", "Die App und ihre Daten werden aus dem Fahrzeug entfernt.",
        "A app e os seus dados serão removidos do carro.", "L'app et ses données seront supprimées de la voiture.",
        "Uygulama ve verileri araçtan silinecek.", "Aplikacja i jej dane zostaną usunięte z auta."),
    "b_uninstall": ("Disinstalla", "Uninstall", "Desinstalar", "Deinstallieren", "Desinstalar", "Désinstaller", "Kaldır", "Odinstaluj"),
    "t_uninstalled": ("%1$s disinstallata", "%1$s uninstalled", "%1$s desinstalada", "%1$s deinstalliert", "%1$s desinstalada", "%1$s désinstallée", "%1$s kaldırıldı", "Odinstalowano: %1$s"),
    "t_not_uninstalled": ("%1$s non è stata disinstallata", "%1$s was not uninstalled", "%1$s no se ha desinstalado", "%1$s wurde nicht deinstalliert", "%1$s não foi desinstalada", "%1$s n'a pas été désinstallée", "%1$s kaldırılmadı", "Nie odinstalowano: %1$s"),
    "t_sys_no_uninstall": (
        "Le app di sistema non si possono disinstallare", "System apps can't be uninstalled", "Las apps del sistema no se pueden desinstalar",
        "System-Apps können nicht deinstalliert werden", "As apps do sistema não podem ser desinstaladas", "Les apps système ne peuvent pas être désinstallées",
        "Sistem uygulamaları kaldırılamaz", "Aplikacji systemowych nie można odinstalować"),

    # ---- aggiornamenti
    "up_checking": ("Controllo aggiornamenti…", "Checking for updates…", "Buscando actualizaciones…", "Suche nach Updates…", "A procurar atualizações…", "Recherche de mises à jour…", "Güncellemeler denetleniyor…", "Sprawdzanie aktualizacji…"),
    "up_latest": ("Hai già l'ultima versione (%1$s)", "You already have the latest version (%1$s)", "Ya tienes la última versión (%1$s)", "Du hast bereits die neueste Version (%1$s)", "Já tens a versão mais recente (%1$s)", "Vous avez déjà la dernière version (%1$s)", "En son sürüm zaten sende (%1$s)", "Masz już najnowszą wersję (%1$s)"),
    "up_check_fail": ("Impossibile controllare: %1$s", "Couldn't check: %1$s", "No se pudo comprobar: %1$s", "Prüfung nicht möglich: %1$s", "Não foi possível verificar: %1$s", "Vérification impossible : %1$s", "Denetlenemedi: %1$s", "Nie udało się sprawdzić: %1$s"),
    "up_avail_title": ("Aggiornamento disponibile: %1$s", "Update available: %1$s", "Actualización disponible: %1$s", "Update verfügbar: %1$s", "Atualização disponível: %1$s", "Mise à jour disponible : %1$s", "Güncelleme var: %1$s", "Dostępna aktualizacja: %1$s"),
    "up_installed": ("Versione installata: %1$s", "Installed version: %1$s", "Versión instalada: %1$s", "Installierte Version: %1$s", "Versão instalada: %1$s", "Version installée : %1$s", "Yüklü sürüm: %1$s", "Zainstalowana wersja: %1$s"),
    "up_news": ("Novità:", "What's new:", "Novedades:", "Neuigkeiten:", "Novidades:", "Nouveautés :", "Yenilikler:", "Nowości:"),
    "b_update": ("Aggiorna", "Update", "Actualizar", "Aktualisieren", "Atualizar", "Mettre à jour", "Güncelle", "Aktualizuj"),
    "b_later": ("Più tardi", "Later", "Más tarde", "Später", "Mais tarde", "Plus tard", "Sonra", "Później"),
    "b_download": ("Scarica", "Download", "Descargar", "Herunterladen", "Transferir", "Télécharger", "İndir", "Pobierz"),
    "up_updating": ("Aggiornamento a %1$s", "Updating to %1$s", "Actualizando a %1$s", "Update auf %1$s", "A atualizar para %1$s", "Mise à jour vers %1$s", "%1$s sürümüne güncelleniyor", "Aktualizacja do %1$s"),
    "up_installing": ("Installazione in corso…", "Installing…", "Instalando…", "Wird installiert…", "A instalar…", "Installation…", "Yükleniyor…", "Instalowanie…"),
    "up_installing_restart": (
        "Installazione in corso…\nL'app si chiuderà e si riaprirà da sola.", "Installing…\nThe app will close and reopen by itself.",
        "Instalando…\nLa app se cerrará y se volverá a abrir sola.", "Wird installiert…\nDie App schließt sich und öffnet sich von selbst wieder.",
        "A instalar…\nA app vai fechar e voltar a abrir sozinha.", "Installation…\nL'app va se fermer et se rouvrir toute seule.",
        "Yükleniyor…\nUygulama kapanıp kendiliğinden yeniden açılacak.", "Instalowanie…\nAplikacja zamknie się i sama otworzy ponownie."),
    "up_confirm_install": (
        "Conferma con «Installa» nella schermata di Android.\nAl termine riapri il Task Manager.", "Confirm with «Install» on the Android screen.\nReopen Task Manager when done.",
        "Confirma con «Instalar» en la pantalla de Android.\nAl terminar, vuelve a abrir Task Manager.", "Bestätige mit „Installieren“ auf dem Android-Bildschirm.\nÖffne danach Task Manager erneut.",
        "Confirma com «Instalar» no ecrã do Android.\nNo fim, volta a abrir o Task Manager.", "Confirmez avec « Installer » sur l'écran Android.\nRouvrez ensuite Task Manager.",
        "Android ekranında «Yükle» ile onayla.\nBitince Task Manager'ı yeniden aç.", "Potwierdź przyciskiem «Zainstaluj» na ekranie Androida.\nPotem otwórz ponownie Task Managera."),
    "up_failed_install": ("L'installazione non è riuscita.", "Installation failed.", "La instalación no se ha completado.", "Die Installation ist fehlgeschlagen.", "A instalação não foi concluída.", "L'installation a échoué.", "Yükleme başarısız oldu.", "Instalacja się nie powiodła."),
    "up_no_details": ("Nessun dettaglio disponibile.", "No details available.", "No hay detalles disponibles.", "Keine Details verfügbar.", "Nenhum detalhe disponível.", "Aucun détail disponible.", "Ayrıntı yok.", "Brak szczegółów."),
    "up_failed": ("Aggiornamento non riuscito: %1$s", "Update failed: %1$s", "Actualización fallida: %1$s", "Update fehlgeschlagen: %1$s", "Falha na atualização: %1$s", "Échec de la mise à jour : %1$s", "Güncelleme başarısız: %1$s", "Aktualizacja nieudana: %1$s"),
    "up_downloading": ("Download in corso…", "Downloading…", "Descargando…", "Wird heruntergeladen…", "A transferir…", "Téléchargement…", "İndiriliyor…", "Pobieranie…"),
    "up_downloading_pct": ("Download in corso… %1$d%%", "Downloading… %1$d%%", "Descargando… %1$d%%", "Wird heruntergeladen… %1$d%%", "A transferir… %1$d%%", "Téléchargement… %1$d%%", "İndiriliyor… %%%1$d", "Pobieranie… %1$d%%"),
    "up_data_title": ("Connessione dati dell'auto", "Car data connection", "Conexión de datos del coche", "Datenverbindung des Fahrzeugs", "Ligação de dados do carro", "Connexion de données de la voiture", "Aracın veri bağlantısı", "Połączenie danych auta"),
    "up_data_msg": (
        "La versione %1$s pesa %2$s. Sei collegato con la connessione dati dell'auto, che ha pochi MB: vuoi scaricarla adesso? In Wi-Fi si scarica da sola.",
        "Version %1$s is %2$s. You're on the car's data connection, which has only a few MB: download it now? On Wi-Fi it downloads by itself.",
        "La versión %1$s ocupa %2$s. Estás con la conexión de datos del coche, que tiene pocos MB: ¿descargarla ahora? Con Wi-Fi se descarga sola.",
        "Version %1$s ist %2$s groß. Du nutzt die Datenverbindung des Fahrzeugs, die nur wenige MB hat: jetzt herunterladen? Im WLAN lädt sie sich von selbst.",
        "A versão %1$s tem %2$s. Estás ligado com os dados do carro, que têm poucos MB: transferi-la agora? Em Wi-Fi transfere-se sozinha.",
        "La version %1$s pèse %2$s. Vous utilisez la connexion de données de la voiture, qui n'a que quelques Mo : la télécharger maintenant ? En Wi-Fi, elle se télécharge seule.",
        "%1$s sürümü %2$s. Aracın veri bağlantısındasın ve yalnızca birkaç MB var: şimdi indirilsin mi? Wi-Fi'de kendiliğinden iner.",
        "Wersja %1$s waży %2$s. Korzystasz z danych auta, które mają tylko kilka MB: pobrać ją teraz? Przez Wi-Fi pobierze się sama."),
    "up_size_unknown": ("dimensione non nota", "unknown size", "tamaño desconocido", "unbekannte Größe", "tamanho desconhecido", "taille inconnue", "boyut bilinmiyor", "nieznany rozmiar"),
    "up_size_mb": ("%1$s MB", "%1$s MB", "%1$s MB", "%1$s MB", "%1$s MB", "%1$s Mo", "%1$s MB", "%1$s MB"),
    "up_notify_ready_title": ("Task Manager %1$s pronto", "Task Manager %1$s ready", "Task Manager %1$s listo", "Task Manager %1$s bereit", "Task Manager %1$s pronto", "Task Manager %1$s prêt", "Task Manager %1$s hazır", "Task Manager %1$s gotowy"),
    "up_notify_ready_text": ("Tocca per installare l'aggiornamento", "Tap to install the update", "Toca para instalar la actualización", "Tippe, um das Update zu installieren", "Toca para instalar a atualização", "Touchez pour installer la mise à jour", "Güncellemeyi yüklemek için dokun", "Dotknij, aby zainstalować aktualizację"),
    "up_notify_data_title": ("Task Manager %1$s disponibile", "Task Manager %1$s available", "Task Manager %1$s disponible", "Task Manager %1$s verfügbar", "Task Manager %1$s disponível", "Task Manager %1$s disponible", "Task Manager %1$s mevcut", "Task Manager %1$s dostępny"),
    "up_notify_data_text": (
        "Pesa %1$s: tocca per decidere se scaricarlo con i dati dell'auto", "It's %1$s: tap to decide whether to download it with the car's data",
        "Ocupa %1$s: toca para decidir si descargarla con los datos del coche", "%1$s groß: tippe, um zu entscheiden, ob du es mit den Fahrzeugdaten lädst",
        "Tem %1$s: toca para decidir se a transferes com os dados do carro", "Pèse %1$s : touchez pour décider de la télécharger avec les données de la voiture",
        "%1$s: aracın verisiyle indirip indirmeyeceğine karar vermek için dokun", "Waży %1$s: dotknij, aby zdecydować, czy pobrać przez dane auta"),
    "up_err_github": ("GitHub ha risposto %1$d", "GitHub answered %1$d", "GitHub ha respondido %1$d", "GitHub hat %1$d geantwortet", "O GitHub respondeu %1$d", "GitHub a répondu %1$d", "GitHub %1$d yanıtını verdi", "GitHub odpowiedział %1$d"),
    "up_err_bad": ("Risposta di GitHub non valida", "Invalid answer from GitHub", "Respuesta de GitHub no válida", "Ungültige Antwort von GitHub", "Resposta do GitHub inválida", "Réponse de GitHub non valide", "GitHub'dan geçersiz yanıt", "Nieprawidłowa odpowiedź GitHuba"),
    "up_err_storage": ("Memoria non disponibile", "Storage not available", "Almacenamiento no disponible", "Speicher nicht verfügbar", "Armazenamento não disponível", "Stockage non disponible", "Depolama kullanılamıyor", "Pamięć niedostępna"),
    "up_err_download": ("Download non riuscito (%1$d)", "Download failed (%1$d)", "Descarga fallida (%1$d)", "Download fehlgeschlagen (%1$d)", "Transferência falhou (%1$d)", "Échec du téléchargement (%1$d)", "İndirme başarısız (%1$d)", "Pobieranie nieudane (%1$d)"),
    "up_err_sha": ("Aggiornamento scartato: il file scaricato non è quello pubblicato (sha256 diverso)",
                   "Update discarded: the downloaded file is not the published one (sha256 mismatch)",
                   "Actualización descartada: el archivo descargado no es el publicado (sha256 distinto)",
                   "Update verworfen: Die heruntergeladene Datei ist nicht die veröffentlichte (sha256 abweichend)",
                   "Atualização rejeitada: o ficheiro transferido não é o publicado (sha256 diferente)",
                   "Mise à jour rejetée : le fichier téléchargé n'est pas celui publié (sha256 différent)",
                   "Güncelleme reddedildi: indirilen dosya yayımlanan dosya değil (sha256 farklı)",
                   "Aktualizacja odrzucona: pobrany plik nie jest opublikowanym plikiem (inny sha256)"),
    "up_err_incomplete": ("Download incompleto", "Incomplete download", "Descarga incompleta", "Download unvollständig", "Transferência incompleta", "Téléchargement incomplet", "İndirme tamamlanmadı", "Pobieranie niepełne"),
    "up_err_installer": ("Impossibile aprire l'installer di Android", "Couldn't open the Android installer", "No se puede abrir el instalador de Android", "Android-Installer konnte nicht geöffnet werden", "Não foi possível abrir o instalador do Android", "Impossible d'ouvrir le programme d'installation Android", "Android yükleyicisi açılamadı", "Nie udało się otworzyć instalatora Androida"),
    "up_not_installed": ("Aggiornamento non installato", "Update not installed", "Actualización no instalada", "Update nicht installiert", "Atualização não instalada", "Mise à jour non installée", "Güncelleme yüklenmedi", "Aktualizacja niezainstalowana"),
    "ch_updates": ("Aggiornamenti", "Updates", "Actualizaciones", "Updates", "Atualizações", "Mises à jour", "Güncellemeler", "Aktualizacje"),

    # ---- tasto al volante
    "ch_key": ("Tasto al volante", "Steering-wheel button", "Botón del volante", "Lenkradtaste", "Botão do volante", "Bouton au volant", "Direksiyon tuşu", "Przycisk na kierownicy"),
    "k_listening": ("In ascolto del tasto al volante", "Listening for the steering-wheel button", "Esperando el botón del volante", "Warte auf die Lenkradtaste", "À espera do botão do volante", "À l'écoute du bouton au volant", "Direksiyon tuşu bekleniyor", "Nasłuchiwanie przycisku na kierownicy"),
    "k_set_title": ("Imposta tasto al volante", "Set steering-wheel button", "Configurar botón del volante", "Lenkradtaste festlegen", "Configurar botão do volante", "Configurer le bouton au volant", "Direksiyon tuşunu ayarla", "Ustaw przycisk na kierownicy"),
    "k_preparing": ("Preparazione…", "Preparing…", "Preparando…", "Vorbereitung…", "A preparar…", "Préparation…", "Hazırlanıyor…", "Przygotowanie…"),
    "k_press_now": (
        "Premi ora sul volante il tasto che vuoi usare…\n(hai 20 secondi)", "Press the steering-wheel button you want to use now…\n(you have 20 seconds)",
        "Pulsa ahora en el volante el botón que quieres usar…\n(tienes 20 segundos)", "Drücke jetzt die Lenkradtaste, die du verwenden möchtest…\n(du hast 20 Sekunden)",
        "Prime agora no volante o botão que queres usar…\n(tens 20 segundos)", "Appuyez maintenant sur le bouton au volant que vous voulez utiliser…\n(vous avez 20 secondes)",
        "Şimdi kullanmak istediğin direksiyon tuşuna bas…\n(20 saniyen var)", "Naciśnij teraz przycisk na kierownicy, którego chcesz używać…\n(masz 20 sekund)"),
    "k_none_detected": (
        "Nessun tasto rilevato.\n\nProva con un altro tasto: alcuni tasti del volante vengono gestiti direttamente dall'auto e non arrivano ad Android.",
        "No button detected.\n\nTry another button: some steering-wheel buttons are handled directly by the car and never reach Android.",
        "No se ha detectado ningún botón.\n\nPrueba con otro botón: algunos botones del volante los gestiona directamente el coche y no llegan a Android.",
        "Keine Taste erkannt.\n\nVersuche eine andere Taste: Manche Lenkradtasten werden direkt vom Fahrzeug verarbeitet und erreichen Android nicht.",
        "Nenhum botão detetado.\n\nExperimenta outro botão: alguns botões do volante são geridos diretamente pelo carro e não chegam ao Android.",
        "Aucun bouton détecté.\n\nEssayez un autre bouton : certains boutons au volant sont gérés directement par la voiture et n'arrivent pas à Android.",
        "Tuş algılanmadı.\n\nBaşka bir tuş dene: bazı direksiyon tuşlarını doğrudan araç yönetir ve Android'e ulaşmaz.",
        "Nie wykryto przycisku.\n\nSpróbuj innego: niektóre przyciski na kierownicy obsługuje bezpośrednio auto i nie docierają do Androida."),
    "k_need_a11y": (
        "Per usare il tasto al volante attiva «Task Manager» in Impostazioni → Accessibilità, poi torna qui e riprova.",
        "To use the steering-wheel button, enable «Task Manager» in Settings → Accessibility, then come back and try again.",
        "Para usar el botón del volante activa «Task Manager» en Ajustes → Accesibilidad, luego vuelve aquí e inténtalo de nuevo.",
        "Um die Lenkradtaste zu nutzen, aktiviere „Task Manager“ unter Einstellungen → Bedienungshilfen, komm dann hierher zurück und versuche es erneut.",
        "Para usar o botão do volante ativa «Task Manager» em Definições → Acessibilidade, depois volta aqui e tenta de novo.",
        "Pour utiliser le bouton au volant, activez « Task Manager » dans Paramètres → Accessibilité, puis revenez ici et réessayez.",
        "Direksiyon tuşunu kullanmak için Ayarlar → Erişilebilirlik'te «Task Manager»ı aç, sonra buraya dönüp yeniden dene.",
        "Aby używać przycisku na kierownicy, włącz «Task Manager» w Ustawienia → Ułatwienia dostępu, potem wróć tu i spróbuj ponownie."),
    "k_set": ("Tasto impostato: %1$s", "Button set: %1$s", "Botón configurado: %1$s", "Taste festgelegt: %1$s", "Botão configurado: %1$s", "Bouton configuré : %1$s", "Tuş ayarlandı: %1$s", "Ustawiono przycisk: %1$s"),
    "k_toggles": ("Premendolo aprirai e chiuderai il Task Manager.", "Pressing it will open and close Task Manager.", "Al pulsarlo abrirás y cerrarás Task Manager.", "Damit öffnest und schließt du Task Manager.", "Ao premi-lo abres e fechas o Task Manager.", "En appuyant dessus, vous ouvrirez et fermerez Task Manager.", "Ona basınca Task Manager açılıp kapanır.", "Naciskając go, otworzysz i zamkniesz Task Managera."),
    "k_toggles_keeps": (
        "Premendolo aprirai e chiuderai il Task Manager. Nota: questo tasto manterrà anche la sua funzione originale.",
        "Pressing it will open and close Task Manager. Note: this button also keeps its original function.",
        "Al pulsarlo abrirás y cerrarás Task Manager. Nota: este botón mantendrá también su función original.",
        "Damit öffnest und schließt du Task Manager. Hinweis: Die Taste behält auch ihre ursprüngliche Funktion.",
        "Ao premi-lo abres e fechas o Task Manager. Nota: este botão também mantém a sua função original.",
        "En appuyant dessus, vous ouvrirez et fermerez Task Manager. Remarque : ce bouton garde aussi sa fonction d'origine.",
        "Ona basınca Task Manager açılıp kapanır. Not: bu tuş asıl işlevini de korur.",
        "Naciskając go, otworzysz i zamkniesz Task Managera. Uwaga: przycisk zachowa też swoją pierwotną funkcję."),
    "t_key_removed": ("Tasto rimosso", "Button removed", "Botón eliminado", "Taste entfernt", "Botão removido", "Bouton supprimé", "Tuş kaldırıldı", "Usunięto przycisk"),

    # ---- impostazioni: menu
    "set_title": ("Impostazioni", "Settings", "Ajustes", "Einstellungen", "Definições", "Réglages", "Ayarlar", "Ustawienia"),
    "sec_app": ("App", "Apps", "Apps", "Apps", "Apps", "Apps", "Uygulamalar", "Aplikacje"),
    "sec_app_sub": ("Quali app vedere e chiudere", "Which apps to see and close", "Qué apps ver y cerrar", "Welche Apps sichtbar sind und geschlossen werden", "Que apps ver e fechar", "Quelles apps voir et fermer", "Hangi uygulamalar görünür ve kapanır", "Które aplikacje widzieć i zamykać"),
    "sec_key": ("Tasto al volante", "Steering-wheel button", "Botón del volante", "Lenkradtaste", "Botão do volante", "Bouton au volant", "Direksiyon tuşu", "Przycisk na kierownicy"),
    "sec_key_sub": ("Apri il Task Manager dal volante", "Open Task Manager from the wheel", "Abre Task Manager desde el volante", "Task Manager vom Lenkrad öffnen", "Abre o Task Manager no volante", "Ouvrir Task Manager depuis le volant", "Task Manager'ı direksiyondan aç", "Otwieraj Task Managera z kierownicy"),
    "sec_uninstall": ("Disinstalla app", "Uninstall apps", "Desinstalar apps", "Apps deinstallieren", "Desinstalar apps", "Désinstaller des apps", "Uygulama kaldır", "Odinstaluj aplikacje"),
    "sec_uninstall_sub": ("Togli le app che hai installato", "Remove the apps you installed", "Quita las apps que instalaste", "Selbst installierte Apps entfernen", "Remove as apps que instalaste", "Retirer les apps installées", "Yüklediğin uygulamaları kaldır", "Usuń zainstalowane aplikacje"),
    "sec_look": ("Aspetto e lingua", "Look and language", "Aspecto e idioma", "Aussehen und Sprache", "Aspeto e idioma", "Apparence et langue", "Görünüm ve dil", "Wygląd i język"),
    "sec_look_sub": ("Tema giorno/notte e lingua", "Day/night theme and language", "Tema día/noche e idioma", "Tag-/Nachtdesign und Sprache", "Tema dia/noite e idioma", "Thème jour/nuit et langue", "Gündüz/gece teması ve dil", "Motyw dzień/noc i język"),
    "sec_system": ("Sistema", "System", "Sistema", "System", "Sistema", "Système", "Sistem", "System"),
    "sec_system_sub": ("Modalità, aggiornamenti e log", "Mode, updates and logs", "Modo, actualizaciones y registros", "Modus, Updates und Logs", "Modo, atualizações e registos", "Mode, mises à jour et journaux", "Mod, güncellemeler ve kayıtlar", "Tryb, aktualizacje i dzienniki"),
    "s_version": ("Versione %1$s", "Version %1$s", "Versión %1$s", "Version %1$s", "Versão %1$s", "Version %1$s", "Sürüm %1$s", "Wersja %1$s"),
    "s_up_to_date": ("Aggiornata", "Up to date", "Actualizada", "Aktuell", "Atualizada", "À jour", "Güncel", "Aktualna"),
    "s_never_checked": ("Aggiornamenti mai controllati", "Updates never checked", "Actualizaciones sin comprobar", "Updates nie geprüft", "Atualizações nunca verificadas", "Mises à jour jamais vérifiées", "Güncellemeler hiç denetlenmedi", "Aktualizacji nie sprawdzano"),
    "s_available": ("Disponibile la %1$s", "%1$s available", "Disponible la %1$s", "%1$s verfügbar", "Disponível a %1$s", "%1$s disponible", "%1$s mevcut", "Dostępna %1$s"),

    # ---- impostazioni: App
    "g_close_all": ("«Chiudi tutto»", "«Close all»", "«Cerrar todo»", "„Alle schließen“", "«Fechar tudo»", "« Tout fermer »", "«Tümünü kapat»", "«Zamknij wszystko»"),
    "s_skip_system": ("Escludi e nascondi le app di sistema", "Exclude and hide system apps", "Excluir y ocultar las apps del sistema", "System-Apps ausnehmen und ausblenden", "Excluir e ocultar as apps do sistema", "Exclure et masquer les apps système", "Sistem uygulamalarını hariç tut ve gizle", "Wykluczaj i ukrywaj aplikacje systemowe"),
    "s_skip_system_sub": (
        "Radio, navigatore e app dell'auto non compaiono e non si chiudono", "Radio, navigation and car apps don't show up and aren't closed",
        "Radio, navegador y apps del coche no aparecen ni se cierran", "Radio, Navigation und Fahrzeug-Apps erscheinen nicht und werden nicht geschlossen",
        "Rádio, navegação e apps do carro não aparecem nem se fecham", "Radio, navigation et apps de la voiture n'apparaissent pas et ne se ferment pas",
        "Radyo, navigasyon ve araç uygulamaları görünmez ve kapanmaz", "Radio, nawigacja i aplikacje auta nie są widoczne ani zamykane"),
    "s_protected": ("App dell'auto sempre protette", "Car apps always protected", "Apps del coche siempre protegidas", "Fahrzeug-Apps immer geschützt", "Apps do carro sempre protegidas", "Apps de la voiture toujours protégées", "Araç uygulamaları her zaman korunur", "Aplikacje auta zawsze chronione"),
    "s_protected_sub": (
        "Launcher, clima, radio, telefono, 360, CarPlay e Android Auto: non si chiudono e non si disinstallano mai",
        "Launcher, climate, radio, phone, 360, CarPlay and Android Auto: never closed or uninstalled",
        "Launcher, clima, radio, teléfono, 360, CarPlay y Android Auto: nunca se cierran ni se desinstalan",
        "Launcher, Klima, Radio, Telefon, 360, CarPlay und Android Auto: werden nie geschlossen oder deinstalliert",
        "Launcher, clima, rádio, telefone, 360, CarPlay e Android Auto: nunca se fecham nem se desinstalam",
        "Launcher, climatisation, radio, téléphone, 360, CarPlay et Android Auto : jamais fermés ni désinstallés",
        "Başlatıcı, klima, radyo, telefon, 360, CarPlay ve Android Auto: asla kapatılmaz veya kaldırılmaz",
        "Launcher, klimatyzacja, radio, telefon, 360, CarPlay i Android Auto: nigdy nie są zamykane ani odinstalowywane"),
    "g_list": ("Elenco", "List", "Lista", "Liste", "Lista", "Liste", "Liste", "Lista"),
    "s_sort": ("Ordina per", "Sort by", "Ordenar por", "Sortieren nach", "Ordenar por", "Trier par", "Sırala", "Sortuj według"),
    "s_sort_ram": ("Memoria", "Memory", "Memoria", "Speicher", "Memória", "Mémoire", "Bellek", "Pamięć"),
    "s_sort_name": ("Nome", "Name", "Nombre", "Name", "Nome", "Nom", "Ad", "Nazwa"),
    "s_show_bg": ("Mostra anche i servizi in background", "Also show background services", "Mostrar también los servicios en segundo plano", "Auch Hintergrunddienste anzeigen", "Mostrar também os serviços em segundo plano", "Afficher aussi les services en arrière-plan", "Arka plan hizmetlerini de göster", "Pokazuj też usługi w tle"),
    "s_show_bg_sub": ("Avanzato: chiudili solo se sai cosa fanno", "Advanced: close them only if you know what they do", "Avanzado: ciérralos solo si sabes lo que hacen", "Erweitert: nur schließen, wenn du weißt, was sie tun", "Avançado: fecha-os só se souberes o que fazem", "Avancé : fermez-les seulement si vous savez ce qu'ils font", "Gelişmiş: yalnızca ne yaptıklarını biliyorsan kapat", "Zaawansowane: zamykaj je tylko, jeśli wiesz, co robią"),
    "g_excluded": ("App escluse da «Chiudi tutto»", "Apps excluded from «Close all»", "Apps excluidas de «Cerrar todo»", "Von „Alle schließen“ ausgenommene Apps", "Apps excluídas de «Fechar tudo»", "Apps exclues de « Tout fermer »", "«Tümünü kapat»tan hariç uygulamalar", "Aplikacje wykluczone z «Zamknij wszystko»"),
    "s_excl_hint": (
        "Accendi l'interruttore delle app da non chiudere mai con «Chiudi tutto» (si possono sempre chiudere una alla volta)",
        "Turn on the switch of the apps never to close with «Close all» (they can always be closed one at a time)",
        "Activa el interruptor de las apps que no se cierran nunca con «Cerrar todo» (siempre se pueden cerrar una a una)",
        "Schalte die Apps ein, die „Alle schließen“ nie schließen soll (einzeln kann man sie immer schließen)",
        "Liga o interruptor das apps que nunca se fecham com «Fechar tudo» (podem sempre fechar-se uma a uma)",
        "Activez l'interrupteur des apps à ne jamais fermer avec « Tout fermer » (on peut toujours les fermer une par une)",
        "«Tümünü kapat» ile hiç kapatılmayacak uygulamaların anahtarını aç (tek tek her zaman kapatılabilir)",
        "Włącz przełącznik aplikacji, których «Zamknij wszystko» nigdy nie zamyka (zawsze można je zamknąć pojedynczo)"),

    # ---- impostazioni: Tasto al volante
    "g_key": ("Tasto", "Button", "Botón", "Taste", "Botão", "Bouton", "Tuş", "Przycisk"),
    "s_key_now": ("Tasto impostato", "Button set", "Botón configurado", "Festgelegte Taste", "Botão configurado", "Bouton configuré", "Ayarlı tuş", "Ustawiony przycisk"),
    "s_key_none": ("Nessun tasto impostato", "No button set", "Ningún botón configurado", "Keine Taste festgelegt", "Nenhum botão configurado", "Aucun bouton configuré", "Ayarlı tuş yok", "Nie ustawiono przycisku"),
    "s_key_via_a11y": ("%1$s · tramite accessibilità", "%1$s · via accessibility", "%1$s · mediante accesibilidad", "%1$s · über Bedienungshilfe", "%1$s · pela acessibilidade", "%1$s · via l'accessibilité", "%1$s · erişilebilirlik ile", "%1$s · przez ułatwienia dostępu"),
    "s_key_via_raw": ("%1$s · tramite getevent", "%1$s · via getevent", "%1$s · mediante getevent", "%1$s · über getevent", "%1$s · via getevent", "%1$s · via getevent", "%1$s · getevent ile", "%1$s · przez getevent"),
    "b_set_key": ("Imposta…", "Set…", "Configurar…", "Festlegen…", "Configurar…", "Configurer…", "Ayarla…", "Ustaw…"),
    "b_remove": ("Rimuovi", "Remove", "Quitar", "Entfernen", "Remover", "Supprimer", "Kaldır", "Usuń"),
    "s_key_long": ("Solo con pressione lunga", "Long press only", "Solo con pulsación larga", "Nur langes Drücken", "Só com pressão longa", "Appui long uniquement", "Yalnızca uzun basış", "Tylko długie naciśnięcie"),
    "s_key_long_sub": ("La pressione breve mantiene la funzione originale del tasto", "A short press keeps the button's original function", "La pulsación corta mantiene la función original del botón", "Kurzes Drücken behält die ursprüngliche Funktion", "A pressão curta mantém a função original do botão", "L'appui court garde la fonction d'origine du bouton", "Kısa basış tuşun asıl işlevini korur", "Krótkie naciśnięcie zachowuje pierwotną funkcję"),

    # ---- impostazioni: Disinstalla app
    "g_uninstall": ("App installate da te", "Apps you installed", "Apps instaladas por ti", "Selbst installierte Apps", "Apps instaladas por ti", "Apps que vous avez installées", "Yüklediğin uygulamalar", "Zainstalowane przez Ciebie"),
    "s_uninstall_note": (
        "Chiede sempre conferma. Le app di sistema non compaiono e non si possono disinstallare.", "It always asks first. System apps aren't listed and can't be uninstalled.",
        "Siempre pide confirmación. Las apps del sistema no aparecen y no se pueden desinstalar.", "Fragt immer nach. System-Apps erscheinen nicht und können nicht deinstalliert werden.",
        "Pede sempre confirmação. As apps do sistema não aparecem e não podem ser desinstaladas.", "Demande toujours confirmation. Les apps système n'apparaissent pas et ne peuvent pas être désinstallées.",
        "Her zaman onay ister. Sistem uygulamaları görünmez ve kaldırılamaz.", "Zawsze pyta o potwierdzenie. Aplikacje systemowe nie są widoczne i nie da się ich odinstalować."),

    # ---- impostazioni: Aspetto e lingua
    "g_theme": ("Tema", "Theme", "Tema", "Design", "Tema", "Thème", "Tema", "Motyw"),
    "theme_auto": ("Automatico", "Automatic", "Automático", "Automatisch", "Automático", "Automatique", "Otomatik", "Automatyczny"),
    "theme_day": ("Giorno", "Day", "Día", "Tag", "Dia", "Jour", "Gündüz", "Dzień"),
    "theme_night": ("Notte", "Night", "Noche", "Nacht", "Noite", "Nuit", "Gece", "Noc"),
    "s_theme_sub": ("Automatico: segue il tema del launcher MG4", "Automatic: follows the MG4 launcher theme", "Automático: sigue el tema del launcher MG4", "Automatisch: folgt dem Design des MG4-Launchers", "Automático: segue o tema do launcher MG4", "Automatique : suit le thème du launcher MG4", "Otomatik: MG4 başlatıcısının temasını izler", "Automatyczny: zgodny z motywem launchera MG4"),
    "g_lang": ("Lingua", "Language", "Idioma", "Sprache", "Idioma", "Langue", "Dil", "Język"),
    "lang_auto": ("Automatica", "Automatic", "Automático", "Automatisch", "Automático", "Automatique", "Otomatik", "Automatyczny"),
    "s_lang_auto_sub": ("Automatica: segue la lingua dell'auto (ora %1$s)", "Automatic: follows the car's language (now %1$s)", "Automático: sigue el idioma del coche (ahora %1$s)", "Automatisch: folgt der Fahrzeugsprache (jetzt %1$s)", "Automático: segue o idioma do carro (agora %1$s)", "Automatique : suit la langue de la voiture (maintenant %1$s)", "Otomatik: aracın dilini izler (şu an %1$s)", "Automatyczny: zgodny z językiem auta (teraz %1$s)"),

    # ---- impostazioni: Sistema
    "g_mode": ("Modalità", "Mode", "Modo", "Modus", "Modo", "Mode", "Mod", "Tryb"),
    "s_mode_system": ("Sistema", "System", "Sistema", "System", "Sistema", "Système", "Sistem", "Systemowy"),
    "s_mode_system_sub": ("Firmata con la chiave dell'auto: chiusura istantanea senza ADB, nessun permesso da attivare", "Signed with the car key: instant close without ADB, no permission to enable", "Firmada con la clave del coche: cierre instantáneo sin ADB, ningún permiso que activar", "Mit dem Fahrzeugschlüssel signiert: sofortiges Schließen ohne ADB, keine Berechtigung zu aktivieren", "Assinada com a chave do carro: fecho instantâneo sem ADB, nenhuma permissão a ativar", "Signée avec la clé de la voiture : fermeture instantanée sans ADB, aucune autorisation à activer", "Araç anahtarıyla imzalı: ADB olmadan anında kapatma, açılacak izin yok", "Podpisana kluczem auta: natychmiastowe zamykanie bez ADB, bez uprawnień do włączania"),
    "s_mode_adb": ("Completa (ADB)", "Full (ADB)", "Completo (ADB)", "Voll (ADB)", "Completo (ADB)", "Complet (ADB)", "Tam (ADB)", "Pełny (ADB)"),
    "s_mode_adb_sub": ("ADB dell'auto raggiungibile: chiusura istantanea e aggiornamenti silenziosi", "Car ADB reachable: instant close and silent updates", "ADB del coche accesible: cierre instantáneo y actualizaciones silenciosas", "ADB des Fahrzeugs erreichbar: sofortiges Schließen und stille Updates", "ADB do carro acessível: fecho instantâneo e atualizações silenciosas", "ADB de la voiture accessible : fermeture instantanée et mises à jour silencieuses", "Araç ADB'sine erişiliyor: anında kapatma ve sessiz güncellemeler", "ADB auta dostępne: natychmiastowe zamykanie i ciche aktualizacje"),
    "s_mode_base": ("Base", "Basic", "Básico", "Basis", "Básico", "De base", "Temel", "Podstawowy"),
    "s_mode_base_sub": ("Né firma di sistema né ADB: le app si chiudono tramite accessibilità", "Neither system signature nor ADB: apps are closed via accessibility", "Ni firma de sistema ni ADB: las apps se cierran mediante accesibilidad", "Weder Systemsignatur noch ADB: Apps werden über die Bedienungshilfe geschlossen", "Nem assinatura de sistema nem ADB: as apps fecham-se pela acessibilidade", "Ni signature système ni ADB : les apps sont fermées via l'accessibilité", "Ne sistem imzası ne ADB: uygulamalar erişilebilirlikle kapatılır", "Ani podpis systemowy, ani ADB: aplikacje zamyka się przez ułatwienia dostępu"),
    "s_edition": ("Edizione installata", "Installed edition", "Edición instalada", "Installierte Edition", "Edição instalada", "Édition installée", "Yüklü sürüm türü", "Zainstalowana wersja"),
    "s_edition_system": ("Di sistema (MG4-TaskManager-system.apk)", "System (MG4-TaskManager-system.apk)", "De sistema (MG4-TaskManager-system.apk)", "System (MG4-TaskManager-system.apk)", "De sistema (MG4-TaskManager-system.apk)", "Système (MG4-TaskManager-system.apk)", "Sistem (MG4-TaskManager-system.apk)", "Systemowa (MG4-TaskManager-system.apk)"),
    "s_edition_normal": ("Normale (MG4-TaskManager.apk)", "Normal (MG4-TaskManager.apk)", "Normal (MG4-TaskManager.apk)", "Normal (MG4-TaskManager.apk)", "Normal (MG4-TaskManager.apk)", "Normale (MG4-TaskManager.apk)", "Normal (MG4-TaskManager.apk)", "Zwykła (MG4-TaskManager.apk)"),
    "s_a11y": ("Accessibilità", "Accessibility", "Accesibilidad", "Bedienungshilfe", "Acessibilidade", "Accessibilité", "Erişilebilirlik", "Ułatwienia dostępu"),
    "s_on": ("Attiva", "On", "Activa", "Aktiv", "Ativa", "Activée", "Açık", "Włączone"),
    "s_off": ("Non attiva", "Off", "No activa", "Nicht aktiv", "Não ativa", "Désactivée", "Kapalı", "Wyłączone"),
    "b_enable": ("Attiva", "Enable", "Activar", "Aktivieren", "Ativar", "Activer", "Aç", "Włącz"),
    "s_adb_addr": ("Indirizzo ADB", "ADB address", "Dirección ADB", "ADB-Adresse", "Endereço ADB", "Adresse ADB", "ADB adresi", "Adres ADB"),
    "s_adb_addr_sub": ("Avanzato: di solito 127.0.0.1 porta 5555", "Advanced: usually 127.0.0.1 port 5555", "Avanzado: normalmente 127.0.0.1 puerto 5555", "Erweitert: meist 127.0.0.1 Port 5555", "Avançado: normalmente 127.0.0.1 porta 5555", "Avancé : en général 127.0.0.1 port 5555", "Gelişmiş: genelde 127.0.0.1 bağlantı noktası 5555", "Zaawansowane: zwykle 127.0.0.1 port 5555"),
    "b_save": ("Salva", "Save", "Guardar", "Speichern", "Guardar", "Enregistrer", "Kaydet", "Zapisz"),
    "t_saved": ("Salvato", "Saved", "Guardado", "Gespeichert", "Guardado", "Enregistré", "Kaydedildi", "Zapisano"),
    "g_updates": ("Aggiornamenti", "Updates", "Actualizaciones", "Updates", "Atualizações", "Mises à jour", "Güncellemeler", "Aktualizacje"),
    "s_auto_check": ("Controlla da solo", "Check automatically", "Comprobar automáticamente", "Automatisch prüfen", "Verificar automaticamente", "Vérifier automatiquement", "Otomatik denetle", "Sprawdzaj automatycznie"),
    "s_auto_check_sub": (
        "All'accensione e ogni 6 ore. In Wi-Fi scarica da solo; con i dati dell'auto chiede prima", "At power-on and every 6 hours. On Wi-Fi it downloads by itself; on the car's data it asks first",
        "Al encender y cada 6 horas. Con Wi-Fi descarga solo; con los datos del coche pregunta antes", "Beim Einschalten und alle 6 Stunden. Im WLAN lädt es selbst; mit Fahrzeugdaten fragt es vorher",
        "Ao ligar e a cada 6 horas. Em Wi-Fi transfere sozinho; com os dados do carro pergunta antes", "Au démarrage et toutes les 6 heures. En Wi-Fi il télécharge seul ; avec les données de la voiture il demande d'abord",
        "Açılışta ve 6 saatte bir. Wi-Fi'de kendisi indirir; araç verisinde önce sorar", "Przy uruchomieniu i co 6 godzin. Przez Wi-Fi pobiera sam; przez dane auta najpierw pyta"),
    "s_auto_install": ("Installa da solo", "Install automatically", "Instalar automáticamente", "Automatisch installieren", "Instalar automaticamente", "Installer automatiquement", "Otomatik yükle", "Instaluj automatycznie"),
    "s_auto_install_sub": ("Senza ADB serve comunque un tocco su «Installa»", "Without ADB a tap on «Install» is still needed", "Sin ADB hace falta igualmente tocar «Instalar»", "Ohne ADB ist trotzdem ein Tippen auf „Installieren“ nötig", "Sem ADB é preciso tocar em «Instalar» na mesma", "Sans ADB, il faut quand même toucher « Installer »", "ADB olmadan yine de «Yükle»ye dokunmak gerekir", "Bez ADB trzeba i tak dotknąć «Zainstaluj»"),
    "s_installed_ver": ("Versione installata", "Installed version", "Versión instalada", "Installierte Version", "Versão instalada", "Version installée", "Yüklü sürüm", "Zainstalowana wersja"),
    "b_check_now": ("Controlla ora", "Check now", "Buscar ahora", "Jetzt prüfen", "Verificar agora", "Vérifier maintenant", "Şimdi denetle", "Sprawdź teraz"),
    "g_log": ("Log", "Logs", "Registros", "Logs", "Registos", "Journaux", "Kayıtlar", "Dzienniki"),
    "s_log_auto": ("Invio automatico dei log", "Send logs automatically", "Enviar registros automáticamente", "Logs automatisch senden", "Enviar registos automaticamente", "Envoyer les journaux automatiquement", "Kayıtları otomatik gönder", "Wysyłaj dzienniki automatycznie"),
    "s_log_auto_sub": (
        "Al massimo ogni 10 minuti e solo se c'è qualcosa di nuovo. Niente dati personali", "At most every 10 minutes and only if there's something new. No personal data",
        "Como mucho cada 10 minutos y solo si hay algo nuevo. Sin datos personales", "Höchstens alle 10 Minuten und nur bei Neuem. Keine persönlichen Daten",
        "No máximo a cada 10 minutos e só se houver algo novo. Sem dados pessoais", "Au plus toutes les 10 minutes et seulement s'il y a du nouveau. Aucune donnée personnelle",
        "En fazla 10 dakikada bir ve yalnızca yeni bir şey varsa. Kişisel veri yok", "Najwyżej co 10 minut i tylko, gdy jest coś nowego. Bez danych osobowych"),
    "s_log_send": ("Invia log ora", "Send logs now", "Enviar registros ahora", "Logs jetzt senden", "Enviar registos agora", "Envoyer les journaux maintenant", "Kayıtları şimdi gönder", "Wyślij dzienniki teraz"),
    "s_log_last": ("Ultimo invio: %1$s", "Last sent: %1$s", "Último envío: %1$s", "Zuletzt gesendet: %1$s", "Último envio: %1$s", "Dernier envoi : %1$s", "Son gönderim: %1$s", "Ostatnie wysłanie: %1$s"),
    "s_log_never": ("Mai inviati", "Never sent", "Nunca enviados", "Nie gesendet", "Nunca enviados", "Jamais envoyés", "Hiç gönderilmedi", "Nigdy nie wysłano"),
    "b_send": ("Invia", "Send", "Enviar", "Senden", "Enviar", "Envoyer", "Gönder", "Wyślij"),
    "t_log_sent": ("Log inviati", "Logs sent", "Registros enviados", "Logs gesendet", "Registos enviados", "Journaux envoyés", "Kayıtlar gönderildi", "Wysłano dzienniki"),
    "t_log_failed": ("Log non inviati: %1$s", "Logs not sent: %1$s", "Registros no enviados: %1$s", "Logs nicht gesendet: %1$s", "Registos não enviados: %1$s", "Journaux non envoyés : %1$s", "Kayıtlar gönderilmedi: %1$s", "Nie wysłano dzienników: %1$s"),
    "t_log_off": ("Questa versione non invia i log", "This version doesn't send logs", "Esta versión no envía registros", "Diese Version sendet keine Logs", "Esta versão não envia registos", "Cette version n'envoie pas de journaux", "Bu sürüm kayıt göndermiyor", "Ta wersja nie wysyła dzienników"),
    "t_log_sending": ("Invio dei log…", "Sending logs…", "Enviando registros…", "Logs werden gesendet…", "A enviar registos…", "Envoi des journaux…", "Kayıtlar gönderiliyor…", "Wysyłanie dzienników…"),
    # 1.5.3: voce Licenza (regola comune MG4 del 19/12) — ordine: it, en, es, de, pt, fr, tr, pl
    "s_license": ("Licenza", "License", "Licencia", "Lizenz", "Licença", "Licence", "Lisans", "Licencja"),
    "lic_copyright": ("%1$s © 2026 ernestomicco2026-cell e gli autori dei contributi",
                      "%1$s © 2026 ernestomicco2026-cell and the contributors",
                      "%1$s © 2026 ernestomicco2026-cell y los autores de las contribuciones",
                      "%1$s © 2026 ernestomicco2026-cell und die Autoren der Beiträge",
                      "%1$s © 2026 ernestomicco2026-cell e os autores das contribuições",
                      "%1$s © 2026 ernestomicco2026-cell et les auteurs des contributions",
                      "%1$s © 2026 ernestomicco2026-cell ve katkıda bulunanlar",
                      "%1$s © 2026 ernestomicco2026-cell i autorzy wkładów"),
    "lic_free": ("Software libero con licenza GNU GPL-3.0 o successive: si può usare, studiare, modificare e ridistribuire con la stessa licenza.",
                 "Free software under the GNU GPL-3.0 or later: you may use, study, modify and redistribute it under the same license.",
                 "Software libre con licencia GNU GPL-3.0 o posterior: se puede usar, estudiar, modificar y redistribuir con la misma licencia.",
                 "Freie Software unter der GNU GPL-3.0 oder später: Sie darf unter derselben Lizenz genutzt, untersucht, verändert und weitergegeben werden.",
                 "Software livre com licença GNU GPL-3.0 ou posterior: pode ser usado, estudado, modificado e redistribuído com a mesma licença.",
                 "Logiciel libre sous licence GNU GPL-3.0 ou ultérieure : on peut l'utiliser, l'étudier, le modifier et le redistribuer sous la même licence.",
                 "GNU GPL-3.0 veya sonraki sürümleri lisanslı özgür yazılım: aynı lisansla kullanılabilir, incelenebilir, değiştirilebilir ve yeniden dağıtılabilir.",
                 "Wolne oprogramowanie na licencji GNU GPL-3.0 lub nowszej: można je używać, badać, zmieniać i rozpowszechniać na tej samej licencji."),
    "lic_warranty": ("Fornito senza alcuna garanzia.", "Provided without any warranty.", "Se proporciona sin ninguna garantía.",
                     "Ohne jegliche Gewährleistung.", "Fornecido sem qualquer garantia.", "Fourni sans aucune garantie.",
                     "Hiçbir garanti olmadan sunulur.", "Dostarczane bez żadnej gwarancji."),
    "lic_source": ("Codice sorgente: %1$s", "Source code: %1$s", "Código fuente: %1$s", "Quellcode: %1$s",
                   "Código-fonte: %1$s", "Code source : %1$s", "Kaynak kodu: %1$s", "Kod źródłowy: %1$s"),
    "lic_third": ("Parti di terzi: la chiave di firma «platform» di prova di AOSP (Android Open Source Project, Apache License 2.0), usata solo per firmare l'edizione di sistema. Marchi e loghi di MG e SAIC restano dei loro proprietari.",
                  "Third-party parts: the AOSP test «platform» signing key (Android Open Source Project, Apache License 2.0), used only to sign the system edition. MG and SAIC trademarks and logos belong to their owners.",
                  "Partes de terceros: la clave de firma «platform» de prueba de AOSP (Android Open Source Project, Apache License 2.0), usada solo para firmar la edición de sistema. Las marcas y logotipos de MG y SAIC pertenecen a sus propietarios.",
                  "Teile Dritter: der AOSP-Test-Signaturschlüssel „platform“ (Android Open Source Project, Apache License 2.0), nur zum Signieren der Systemausgabe. Marken und Logos von MG und SAIC gehören ihren Inhabern.",
                  "Partes de terceiros: a chave de assinatura «platform» de teste do AOSP (Android Open Source Project, Apache License 2.0), usada só para assinar a edição de sistema. As marcas e logótipos da MG e da SAIC pertencem aos seus proprietários.",
                  "Parties tierces : la clé de signature « platform » de test d'AOSP (Android Open Source Project, Apache License 2.0), utilisée seulement pour signer l'édition système. Les marques et logos de MG et SAIC appartiennent à leurs propriétaires.",
                  "Üçüncü taraf parçalar: AOSP'nin deneme «platform» imza anahtarı (Android Open Source Project, Apache License 2.0), yalnızca sistem sürümünü imzalamak için. MG ve SAIC markaları ve logoları sahiplerine aittir.",
                  "Części stron trzecich: testowy klucz podpisu „platform” z AOSP (Android Open Source Project, Apache License 2.0), używany tylko do podpisania edycji systemowej. Znaki towarowe i logo MG i SAIC należą do ich właścicieli."),
    "b_license_read": ("Leggi la licenza", "Read the license", "Leer la licencia", "Lizenz lesen", "Ler a licença",
                       "Lire la licence", "Lisansı oku", "Przeczytaj licencję"),
    "t_license_missing": ("Testo della licenza non trovato", "License text not found", "Texto de la licencia no encontrado",
                          "Lizenztext nicht gefunden", "Texto da licença não encontrado", "Texte de la licence introuvable",
                          "Lisans metni bulunamadı", "Nie znaleziono tekstu licencji"),
    "s_uninstall_self": ("Disinstalla Task Manager", "Uninstall Task Manager", "Desinstalar Task Manager", "Task Manager deinstallieren", "Desinstalar o Task Manager", "Désinstaller Task Manager", "Task Manager'ı kaldır", "Odinstaluj Task Manager"),
    "s_uninstall_self_sub": (
        "Le app si riaprono normalmente e niente dell'auto viene modificato", "Apps reopen normally and nothing in the car is changed",
        "Las apps se vuelven a abrir con normalidad y no se cambia nada del coche", "Apps öffnen sich normal und am Fahrzeug wird nichts geändert",
        "As apps voltam a abrir normalmente e nada no carro é alterado", "Les apps se rouvrent normalement et rien n'est modifié dans la voiture",
        "Uygulamalar normal açılır ve araçta hiçbir şey değişmez", "Aplikacje otwierają się normalnie, a w aucie nic się nie zmienia"),
    "q_uninstall_self": ("Disinstallare Task Manager?", "Uninstall Task Manager?", "¿Desinstalar Task Manager?", "Task Manager deinstallieren?", "Desinstalar o Task Manager?", "Désinstaller Task Manager ?", "Task Manager kaldırılsın mı?", "Odinstalować Task Manager?"),
}


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    bad = [k for k, v in S.items() if len(v) != len(LANGS)]
    if bad:
        sys.exit("voci senza %d traduzioni: %s" % (len(LANGS), bad))
    keys = list(S.keys())
    data = {"langs": LANGS, "default": "it", "first_id": FIRST_ID, "keys": keys,
            "values": {lang: [S[k][i] for k in keys] for i, lang in enumerate(LANGS)}}
    os.makedirs(os.path.join(root, "res"), exist_ok=True)
    with open(os.path.join(root, "res", "strings.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")
    lines = ["package it.mg4.taskmanager;", "",
             "/** Generato da tools/i18n.py: non modificare a mano. Identificativi dei testi (risorse \"string\"). */",
             "public final class S {", "    private S() {", "    }", ""]
    for i, k in enumerate(keys):
        lines.append("    public static final int %s = 0x%08X;" % (k, FIRST_ID + i))
    lines.append("}")
    with open(os.path.join(root, "src", "it", "mg4", "taskmanager", "S.java"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print("%d testi × %d lingue" % (len(S), len(LANGS)))


if __name__ == "__main__":
    main()
