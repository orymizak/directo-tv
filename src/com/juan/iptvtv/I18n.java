package com.juan.iptvtv;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lightweight internationalization system for the UI and M3U categories.
 * Defaults to English ("en") and supports English, Spanish, Portuguese, French,
 * Italian, German, Catalan, and System Automatic ("auto").
 */
final class I18n {
    static final String[][] UI_LANGUAGES = {
        { "en", "English" },
        { "es", "Español" },
        { "pt", "Português" },
        { "fr", "Français" },
        { "it", "Italiano" },
        { "de", "Deutsch" },
        { "ca", "Català" },
        { "auto", "Automatic (System)" }
    };

    private static volatile String activeLang = "en";

    private static final String[] KEYS = {
        "only_active", "all", "refresh", "options", "about", "search_hint",
        "footer_touch", "footer_tv", "downloading", "loading", "checking", "no_signal",
        "active_count", "hidden_dead", "toast_only_active", "toast_show_all",
        "toast_updated", "toast_fallback_lang", "toast_offline_cache", "download_err",
        "fav_added", "fav_removed", "channels_word", "hidden_word",
        "empty_favs", "empty_dead", "empty_group", "search_label", "results_word", "no_results",
        "opt_title", "opt_quality", "opt_q_auto", "opt_q_2160", "opt_q_1080", "opt_q_720", "opt_q_480", "opt_q_360",
        "opt_iptv_lang", "opt_custom_ip", "opt_custom_ip_hint", "opt_ui_lang",
        "opt_favs_top", "opt_hide_dead", "save", "reset", "cancel", "close",
        "toast_saved", "toast_reset", "toast_empty_ip",
        "about_sub", "about_repo", "about_qr",
        "back", "channels_btn", "prev", "next", "fav_btn", "sleep_btn", "quality_btn",
        "pause_btn", "resume_btn", "paused_label",
        "osd_hint", "timeout_err", "audio_only_label", "audio_only_err",
        "play_err", "stream_ended", "err_controls_hint", "open_with", "no_ext_player",
        "qualities_word", "brightness_word", "sleep_title", "sleep_off", " minutes",
        "sleep_off_toast", "sleep_on_toast", "quality_title", "sys_auto",
        "q_fallback_auto", "q_fallback_res",
        "p_opt_quality", "p_opt_sleep_active", "p_opt_sleep", "p_opt_brightness",
        "p_opt_fav_remove", "p_opt_fav_add",
        "partial_audio_modal", "partial_video_modal", "player_btn", "ok_btn",
        "pip_btn", "pip_hint_home", "pip_hint_video",
        "opt_cat_default", "opt_cat_custom", "opt_test_btn", "opt_testing", "opt_test_ok", "opt_test_fail"
    };

    private static final Map<String, Map<String, String>> DICT = new HashMap<>();
    private static final Map<String, Map<String, String>> CAT_DICT = new HashMap<>();

    static {
        addLang("en", new String[] {
            "Active only", "All", "Refresh", "Options", "About", "search channel…",
            "Tap a channel to play   ·   Long press for favorite",
            "OK / Tap: watch channel   ·   Hold OK or MENU: favorite   ·   ◀ ▶: categories / channels",
            "downloading channel list…", "loading channels…", "checking channels… ", " offline",
            " active  ·  ", " offline hidden", "Showing working channels only", "Showing all channels",
            "Playlist updated: ", "Source unavailable. Using default playlist.", "Source unavailable. Keeping cached playlist.",
            "Could not download playlist.\n",
            "Added to favorites: ", "Removed from favorites: ", " channels", " hidden",
            "No favorites yet.\nLong press on a channel to add it.",
            "No channels in this category are working right now.\nPress «Active only» to show all.",
            "No channels in this category.", "search «", " results", "No results for «",
            "Options & Settings", "Adaptive video quality",
            "Automatic", "2160p", "1080p", "720p", "480p", "360p",
            "IPTV channel catalog",
            "Custom IP or URL",
            "E.g. 192.168.1.100:8080/playlist.m3u or https://...",
            "Application language",
            "Show favorite channels at the top of all lists",
            "Automatically hide offline channels",
            "Save", "Reset", "Cancel", "Close",
            "Settings saved", "Settings reset to default", "Empty IP: using default playlist",
            "Optimized TV Player - version ",
            "", "",
            "Back", "Channels", "Previous", "Next", "Favorite", "Sleep", "Quality",
            "Pause", "Resume", "Paused",
            "▲▼  change channel\nOK / ◀ ▶ / Tap  controls",
            "Channel is taking too long to respond.", "Audio only",
            "This channel is only streaming audio at the moment, press PLAYER to try an alternative method, OK to close this modal",
            "Could not play this channel", "Stream has ended.",
            "\n\n▲▼ / Swipe: change channel   ·   OK / Tap: open with external player",
            "Open with…", "No external player installed (try VLC)",
            " qualities", "Brightness", "Sleep Timer", "Off", " minutes",
            "Sleep timer disabled", "Sleep enabled: ", "Video quality · ", "Automatic",
            " unavailable; switching to automatic quality", "p unavailable; using ",
            "Video quality", "Sleep active", "Sleep Timer", "Toggle brightness",
            "Remove from favorites", "Add to favorites",
            "This channel is only streaming audio at the moment, press PLAYER to try an alternative method, OK to close this modal",
            "This channel is only streaming video at the moment, press PLAYER to try an alternative method, OK to close this modal",
            "PLAYER", "OK",
            "PiP", "OK to go fullscreen\nOK hold to close", "OK to swap / fullscreen\nOK hold to close",
            "Default", "Custom URL", "Test", "Testing…", "Connection OK", "No response"
        });

        addLang("es", new String[] {
            "Solo activos", "Todos", "Actualizar", "Opciones", "Acerca de", "buscar canal…",
            "Toca un canal para reproducir   ·   Mantén pulsado para favorito",
            "OK / Toque: ver canal   ·   Mantener OK o MENÚ: favorito   ·   ◀ ▶: categorías / canales",
            "descargando lista de canales…", "cargando canales…", "comprobando canales… ", " sin señal",
            " activos  ·  ", " sin señal ocultos", "Mostrando solo canales que funcionan", "Mostrando todos los canales",
            "Lista actualizada: ", "Fuente no disponible. Usando lista por defecto.", "Fuente no disponible. Manteniendo lista en caché.",
            "No se pudo descargar la lista.\n",
            "Añadido a favoritos: ", "Quitado de favoritos: ", " canales", " ocultos",
            "Aún no tienes favoritos.\nMantén pulsado sobre un canal para añadirlo.",
            "Ningún canal de esta categoría funciona ahora mismo.\nPulsa «Solo activos» para verlos todos.",
            "No hay canales en esta categoría.", "búsqueda «", " resultados", "Sin resultados para «",
            "Opciones y configuración", "Calidad de video adaptativa",
            "Automático", "2160p", "1080p", "720p", "480p", "360p",
            "Catálogo de canales IPTV",
            "IP o URL personalizada",
            "Ej: 192.168.1.100:8080/playlist.m3u o https://...",
            "Idioma de la aplicación",
            "Mostrar canales favoritos arriba en todas las listas",
            "Ocultar automáticamente canales sin señal",
            "Guardar", "Restablecer", "Cancelar", "Cerrar",
            "Configuración guardada", "Opciones restablecidas por defecto", "IP vacía: usando lista por defecto",
            "Reproductor de TV optimizado - versión ",
            "", "",
            "Volver", "Canales", "Anterior", "Siguiente", "Favorito", "Sleep", "Calidad",
            "Pausa", "Reanudar", "En pausa",
            "▲▼  cambiar canal\nOK / ◀ ▶ / Toque  controles",
            "El canal tarda demasiado en responder.", "Solo audio",
            "Este canal sólo está emitiendo audio por el momento, pulsa REPRODUCTOR para probar método alternativo, OK para cerrar este modal",
            "No se pudo reproducir este canal", "La emisión se ha detenido.",
            "\n\n▲▼ / Deslizar: cambiar de canal   ·   OK / Toque: abrir con otro reproductor",
            "Abrir con…", "No hay otro reproductor instalado (prueba VLC)",
            " calidades", "Brillo", "Temporizador Sleep", "Desactivado", " minutos",
            "Temporizador Sleep desactivado", "Sleep activado: ", "Calidad de vídeo · ", "Automático",
            " no disponible; cambiando a calidad automática", "p no disponible; usando ",
            "Calidad de vídeo", "Sleep activo", "Temporizador Sleep", "Alternar brillo",
            "Quitar de favoritos", "Añadir a favoritos",
            "Este canal sólo está emitiendo audio por el momento, pulsa REPRODUCTOR para probar método alternativo, OK para cerrar este modal",
            "Este canal sólo está emitiendo video por el momento, pulsa REPRODUCTOR para probar método alternativo, OK para cerrar este modal",
            "REPRODUCTOR", "OK",
            "PiP", "OK para ir a pantalla completa\nOK hold para cerrar", "OK para ir a pantalla completa / swap\nOK hold para cerrar",
            "Predeterminado", "URL personalizada", "Test", "Probando…", "Conexión OK", "Sin respuesta"
        });

        addLang("pt", new String[] {
            "Só ativos", "Todos", "Atualizar", "Opções", "Sobre", "buscar canal…",
            "Toque num canal para reproduzir   ·   Segure para favorito",
            "OK / Toque: ver canal   ·   Segurar OK ou MENU: favorito   ·   ◀ ▶: categorias / canais",
            "baixando lista de canais…", "carregando canais…", "verificando canais… ", " sem sinal",
            " ativos  ·  ", " sem sinal ocultos", "Mostrando apenas canais ativos", "Mostrando todos os canais",
            "Lista atualizada: ", "Fonte indisponível. Usando lista padrão.", "Fonte indisponível. Mantendo lista em cache.",
            "Não foi possível baixar a lista.\n",
            "Adicionado aos favoritos: ", "Removido dos favoritos: ", " canais", " ocultos",
            "Ainda não tem favoritos.\nSegure sobre um canal para adicioná-lo.",
            "Nenhum canal desta categoria funciona agora.\nPressione «Só ativos» para ver todos.",
            "Não há canais nesta categoria.", "busca «", " resultados", "Sem resultados para «",
            "Opções e configuração", "Qualidade de vídeo adaptativa",
            "Automático", "2160p", "1080p", "720p", "480p", "360p",
            "Catálogo de canais IPTV",
            "IP ou URL personalizada",
            "Ex: 192.168.1.100:8080/playlist.m3u ou https://...",
            "Idioma do aplicativo",
            "Mostrar canais favoritos no topo em todas as listas",
            "Ocultar automaticamente canais sem sinal",
            "Salvar", "Restaurar", "Cancelar", "Fechar",
            "Configuração salva", "Opções restauradas para o padrão", "IP vazio: usando lista padrão",
            "Reprodutor de TV otimizado - versão ",
            "", "",
            "Voltar", "Canais", "Anterior", "Seguinte", "Favorito", "Sleep", "Qualidade",
            "Pausa", "Retomar", "Em pausa",
            "▲▼  mudar canal\nOK / ◀ ▶ / Toque  controles",
            "O canal está demorando muito para responder.", "Somente áudio",
            "Este canal está transmitindo apenas áudio no momento, pressione REPRODUTOR para testar método alternativo, OK para fechar este modal",
            "Não foi possível reproduzir este canal", "A transmissão terminou.",
            "\n\n▲▼ / Deslizar: mudar canal   ·   OK / Toque: abrir com outro reprodutor",
            "Abrir com…", "Nenhum outro reprodutor instalado (experimente o VLC)",
            " qualidades", "Brilho", "Temporizador Sleep", "Desativado", " minutos",
            "Temporizador Sleep desativado", "Sleep ativado: ", "Qualidade de vídeo · ", "Automático",
            " indisponível; mudando para qualidade automática", "p indisponível; usando ",
            "Qualidade de vídeo", "Sleep ativo", "Temporizador Sleep", "Alternar brilho",
            "Remover dos favoritos", "Adicionar aos favoritos",
            "Este canal está transmitindo apenas áudio no momento, pressione REPRODUTOR para testar método alternativo, OK para fechar este modal",
            "Este canal está transmitindo apenas vídeo no momento, pressione REPRODUTOR para testar método alternativo, OK para fechar este modal",
            "REPRODUTOR", "OK",
            "PiP", "OK para tela cheia\nOK hold para fechar", "OK para tela cheia / swap\nOK hold para fechar",
            "Padrão", "URL personalizada", "Test", "Testando…", "Conexão OK", "Sem resposta"
        });

        addLang("fr", new String[] {
            "Actifs seuls", "Tous", "Actualiser", "Options", "À propos", "rechercher une chaîne…",
            "Touchez une chaîne pour lire   ·   Appui long pour favori",
            "OK / Toucher : voir chaîne   ·   Maintenir OK ou MENU : favori   ·   ◀ ▶ : catégories / chaînes",
            "téléchargement de la liste…", "chargement des chaînes…", "vérification des chaînes… ", " hors ligne",
            " actifs  ·  ", " hors ligne masqués", "Affichage des chaînes actives uniquement", "Affichage de toutes les chaînes",
            "Liste mise à jour : ", "Source indisponible. Utilisation de la liste par défaut.", "Source indisponible. Liste en cache conservée.",
            "Impossible de télécharger la liste.\n",
            "Ajouté aux favoris : ", "Retiré des favoris : ", " chaînes", " masquées",
            "Aucun favori pour le moment.\nMaintenez appuyé sur une chaîne pour l'ajouter.",
            "Aucune chaîne de cette catégorie ne fonctionne actuellement.",
            "Aucune chaîne dans cette catégorie.", "recherche «", " résultats", "Aucun résultat pour «",
            "Options et configuration", "Qualité vidéo adaptative",
            "Automatique", "2160p", "1080p", "720p", "480p", "360p",
            "Catalogue de chaînes IPTV",
            "IP ou URL personnalisée",
            "Ex : 192.168.1.100:8080/playlist.m3u ou https://...",
            "Langue de l'application",
            "Afficher les chaînes favorites en haut de toutes les listes",
            "Masquer automatiquement les chaînes hors ligne",
            "Enregistrer", "Réinitialiser", "Annuler", "Fermer",
            "Configuration enregistrée", "Options réinitialisées", "IP vide : liste par défaut utilisée",
            "Lecteur TV optimisé - version ",
            "", "",
            "Retour", "Chaînes", "Précédent", "Suivant", "Favori", "Veille", "Qualité",
            "Pause", "Reprendre", "En pause",
            "▲▼  changer chaîne\nOK / ◀ ▶ / Toucher  contrôles",
            "La chaîne met trop de temps à répondre.", "Audio seul",
            "Cette chaîne ne diffuse que de l'audio pour le moment, appuyez sur LECTEUR pour essayer une méthode alternative, OK pour fermer",
            "Impossible de lire cette chaîne", "La diffusion est terminée.",
            "\n\n▲▼ / Glisser : changer de chaîne   ·   OK / Toucher : lecteur externe",
            "Ouvrir avec…", "Aucun lecteur externe installé (essayez VLC)",
            " qualités", "Luminosité", "Minuterie de veille", "Désactivé", " minutes",
            "Minuterie désactivée", "Veille activée : ", "Qualité vidéo · ", "Automatique",
            " indisponible ; passage en qualité automatique", "p indisponible ; utilisation de ",
            "Qualité vidéo", "Veille active", "Minuterie de veille", "Changer la luminosité",
            "Retirer des favoris", "Ajouter aux favoris",
            "Cette chaîne ne diffuse que de l'audio pour le moment, appuyez sur LECTEUR pour essayer une méthode alternative, OK pour fermer",
            "Cette chaîne ne diffuse que de la vidéo pour le moment, appuyez sur LECTEUR pour essayer une méthode alternative, OK pour fermer",
            "LECTEUR", "OK",
            "PiP", "OK pour plein écran\nOK hold pour fermer", "OK pour plein écran / swap\nOK hold pour fermer",
            "Par défaut", "URL personnalisée", "Test", "Test en cours…", "Connexion OK", "Aucune réponse"
        });

        addLang("it", new String[] {
            "Solo attivi", "Tutti", "Aggiorna", "Opzioni", "Info", "cerca canale…",
            "Tocca un canale per riprodurre   ·   Tieni premuto per preferito",
            "OK / Tocca: guarda canale   ·   Tieni OK o MENU: preferito   ·   ◀ ▶: categorie / canali",
            "scaricamento lista canali…", "caricamento canali…", "verifica canali… ", " senza segnale",
            " attivi  ·  ", " senza segnale nascosti", "Mostrando solo i canali funzionanti", "Mostrando tutti i canali",
            "Lista aggiornata: ", "Fonte non disponibile. Uso lista predefinita.", "Fonte non disponibile. Uso lista in cache.",
            "Impossibile scaricare la lista.\n",
            "Aggiunto ai preferiti: ", "Rimosso dai preferiti: ", " canali", " nascosti",
            "Ancora nessun preferito.\nTieni premuto su un canale per aggiungerlo.",
            "Nessun canale di questa categoria funziona al momento.",
            "Nessun canale in questa categoria.", "ricerca «", " risultati", "Nessun risultato per «",
            "Opzioni e configurazione", "Qualità video adattiva",
            "Automatico", "2160p", "1080p", "720p", "480p", "360p",
            "Catalogo canali IPTV",
            "IP o URL personalizzato",
            "Es: 192.168.1.100:8080/playlist.m3u o https://...",
            "Lingua dell'applicazione",
            "Mostra i canali preferiti in alto in tutte le liste",
            "Nascondi automaticamente i canali senza segnale",
            "Salva", "Ripristina", "Annulla", "Chiudi",
            "Configurazione salvata", "Opzioni ripristinate", "IP vuoto: uso lista predefinita",
            "Lettore TV ottimizzato - versione ",
            "", "",
            "Indietro", "Canali", "Precedente", "Successivo", "Preferito", "Sleep", "Qualità",
            "Pausa", "Riprendi", "In pausa",
            "▲▼  cambia canale\nOK / ◀ ▶ / Tocca  controlli",
            "Il canale impiega troppo tempo a rispondere.", "Solo audio",
            "Questo canale trasmette solo audio al momento, premi LETTORE per provare un metodo alternativo, OK per chiudere",
            "Impossibile riprodurre questo canale", "La trasmissione è terminata.",
            "\n\n▲▼ / Scorri: cambia canale   ·   OK / Tocca: apri con altro lettore",
            "Apri con…", "Nessun altro lettore installato (prova VLC)",
            " qualità", "Luminosità", "Timer Sleep", "Disattivato", " minuti",
            "Timer Sleep disattivato", "Sleep attivato: ", "Qualità video · ", "Automatico",
            " non disponibile; passaggio a qualità automatica", "p non disponibile; uso ",
            "Qualità video", "Sleep attivo", "Timer Sleep", "Cambia luminosità",
            "Rimuovi dai preferiti", "Aggiungi ai preferiti",
            "Questo canale trasmette solo audio al momento, premi LETTORE per provare un metodo alternativo, OK per chiudere",
            "Questo canale trasmette solo video al momento, premi LETTORE per provare un metodo alternativo, OK per chiudere",
            "LETTORE", "OK",
            "PiP", "OK per schermo intero\nOK hold per chiudere", "OK per schermo intero / swap\nOK hold per chiudere",
            "Predefinito", "URL personalizzato", "Test", "Verifica…", "Connessione OK", "Nessuna risposta"
        });

        addLang("de", new String[] {
            "Nur aktive", "Alle", "Aktualisieren", "Optionen", "Über", "Kanal suchen…",
            "Tippen zum Abspielen   ·   Gedrückt halten für Favorit",
            "OK / Tippen: Kanal ansehen   ·   OK halten / MENÜ: Favorit   ·   ◀ ▶: Kategorien / Kanäle",
            "Kanalliste wird heruntergeladen…", "Kanäle werden geladen…", "Kanäle werden geprüft… ", " kein Signal",
            " aktiv  ·  ", " ohne Signal ausgeblendet", "Nur funktionierende Kanäle", "Alle Kanäle anzeigen",
            "Liste aktualisiert: ", "Quelle nicht verfügbar. Standardliste wird verwendet.", "Quelle nicht verfügbar. Cache wird verwendet.",
            "Liste konnte nicht geladen werden.\n",
            "Zu Favoriten hinzugefügt: ", "Aus Favoriten entfernt: ", " Kanäle", " ausgeblendet",
            "Noch keine Favoriten.\nHalte einen Kanal gedrückt, um ihn hinzuzufügen.",
            "Kein Kanal in dieser Kategorie funktioniert derzeit.",
            "Keine Kanäle in dieser Kategorie.", "Suche «", " Ergebnisse", "Keine Ergebnisse für «",
            "Optionen & Einstellungen", "Adaptive Videoqualität",
            "Automatisch", "2160p", "1080p", "720p", "480p", "360p",
            "IPTV-Kanalkatalog",
            "Benutzerdefinierte IP oder URL",
            "z.B. 192.168.1.100:8080/playlist.m3u oder https://...",
            "Anwendungssprache",
            "Favoriten in allen Listen oben anzeigen",
            "Kanäle ohne Signal automatisch ausblenden",
            "Speichern", "Zurücksetzen", "Abbrechen", "Schließen",
            "Einstellungen gespeichert", "Auf Standard zurückgesetzt", "Leere IP: Standardliste verwendet",
            "Optimierter TV-Player - Version ",
            "", "",
            "Zurück", "Kanäle", "Zurück", "Weiter", "Favorit", "Sleep", "Qualität",
            "Pause", "Fortsetzen", "Pausiert",
            "▲▼  Kanal wechseln\nOK / ◀ ▶ / Tippen  Steuerung",
            "Der Kanal antwortet nicht rechtzeitig.", "Nur Audio",
            "Dieser Kanal sendet derzeit nur Audio, drücke PLAYER für eine alternative Methode, OK zum Schließen",
            "Kanal konnte nicht abgespielt werden", "Übertragung beendet.",
            "\n\n▲▼ / Wischen: Kanal wechseln   ·   OK / Tippen: externer Player",
            "Öffnen mit…", "Kein externer Player installiert (versuche VLC)",
            " Qualitäten", "Helligkeit", "Sleep-Timer", "Deaktiviert", " Minuten",
            "Sleep-Timer deaktiviert", "Sleep aktiviert: ", "Videoqualität · ", "Automatisch",
            " nicht verfügbar; Wechsel zu Automatik", "p nicht verfügbar; verwende ",
            "Videoqualität", "Sleep aktiv", "Sleep-Timer", "Helligkeit wechseln",
            "Aus Favoriten entfernen", "Zu Favoriten hinzufügen",
            "Dieser Kanal sendet derzeit nur Audio, drücke PLAYER für eine alternative Methode, OK zum Schließen",
            "Dieser Kanal sendet derzeit nur Video, drücke PLAYER für eine alternative Methode, OK zum Schließen",
            "PLAYER", "OK",
            "PiP", "OK für Vollbild\nOK hold zum Schließen", "OK für Vollbild / Swap\nOK hold zum Schließen",
            "Standard", "Benutzerdefinierte URL", "Test", "Prüfe…", "Verbindung OK", "Keine Antwort"
        });

        addLang("ca", new String[] {
            "Només actius", "Tots", "Actualitzar", "Opcions", "Quant a", "cercar canal…",
            "Toca un canal per reproduir   ·   Mantén premut per a favorit",
            "OK / Toc: veure canal   ·   Mantenir OK o MENÚ: favorit   ·   ◀ ▶: categories / canals",
            "baixant llista de canals…", "carregant canals…", "comprovant canals… ", " sense senyal",
            " actius  ·  ", " sense senyal ocults", "Mostrant només canals que funcionen", "Mostrant tots els canals",
            "Llista actualitzada: ", "Font no disponible. Usant llista per defecte.", "Font no disponible. Mantenint llista en memòria.",
            "No s'ha pogut baixar la llista.\n",
            "Afegit a favorits: ", "Eliminat de favorits: ", " canals", " ocults",
            "Encara no tens favorits.\nMantén premut sobre un canal per afegir-lo.",
            "Cap canal d'aquesta categoria funciona ara mateix.",
            "No hi ha canals en aquesta categoria.", "cerca «", " resultats", "Sense resultats per a «",
            "Opcions i configuració", "Qualitat de vídeo adaptativa",
            "Automàtic", "2160p", "1080p", "720p", "480p", "360p",
            "Catàleg de canals IPTV",
            "IP o URL personalitzada",
            "Ex: 192.168.1.100:8080/playlist.m3u o https://...",
            "Idioma de l'aplicació",
            "Mostrar canals favorits a dalt en totes les llistes",
            "Amagar automàticament canals sense senyal",
            "Desar", "Restablir", "Cancel·lar", "Tancar",
            "Configuració desada", "Opcions restablertes per defecte", "IP buida: usant llista per defecte",
            "Reproductor de TV optimitzat - versió ",
            "", "",
            "Tornar", "Canals", "Anterior", "Següent", "Favorit", "Sleep", "Qualitat",
            "Pausa", "Reprendre", "En pausa",
            "▲▼  canviar canal\nOK / ◀ ▶ / Toc  controls",
            "El canal triga massa a respondre.", "Només àudio",
            "Aquest canal només està emetent àudio de moment, prem REPRODUCTOR per provar un mètode alternatiu, OK per tancar aquest modal",
            "No s'ha pogut reproduir aquest canal", "L'emissió s'ha aturat.",
            "\n\n▲▼ / Lliscar: canviar de canal   ·   OK / Toc: obrir amb un altre reproductor",
            "Obrir amb…", "No hi ha cap altre reproductor instal·lat (prova VLC)",
            " qualitats", "Brillantor", "Temporitzador Sleep", "Desactivat", " minuts",
            "Temporitzador Sleep desactivat", "Sleep activat: ", "Qualitat de vídeo · ", "Automàtic",
            " no disponible; canviant a qualitat automàtica", "p no disponible; usant ",
            "Qualitat de vídeo", "Sleep actiu", "Temporitzador Sleep", "Alternar brillantor",
            "Treure de favorits", "Afegir a favorits",
            "Aquest canal només està emetent àudio de moment, prem REPRODUCTOR per provar un mètode alternatiu, OK per tancar aquest modal",
            "Aquest canal només està emetent vídeo de moment, prem REPRODUCTOR per provar un mètode alternatiu, OK per tancar aquest modal",
            "REPRODUCTOR", "OK",
            "PiP", "OK per a pantalla completa\nOK hold per tancar", "OK per a pantalla completa / swap\nOK hold per tancar",
            "Predeterminat", "URL personalitzada", "Test", "Provant…", "Connexió OK", "Sense resposta"
        });

        String[] catKeys = {
            "animation", "auto", "business", "classic", "comedy", "cooking", "culture",
            "documentary", "education", "entertainment", "family", "general", "interactive",
            "kids", "legislative", "lifestyle", "movies", "music", "news", "outdoor",
            "public", "relax", "religious", "science", "series", "shop", "sports",
            "travel", "weather", "undefined", "xxx"
        };
        addCats("en", catKeys, new String[] {
            "Animation", "Auto", "Business", "Classic", "Comedy", "Cooking", "Culture",
            "Documentary", "Education", "Entertainment", "Family", "General", "Interactive",
            "Kids", "Legislative", "Lifestyle", "Movies", "Music", "News", "Outdoor",
            "Public", "Relax", "Religious", "Science", "Series", "Shop", "Sports",
            "Travel", "Weather", "Other", "Adult"
        });
        addCats("es", catKeys, new String[] {
            "Animación", "Motor", "Negocios", "Clásicos", "Comedia", "Cocina", "Cultura",
            "Documentales", "Educación", "Entretenimiento", "Familia", "General", "Interactivo",
            "Infantil", "Institucional", "Estilo de vida", "Películas", "Música", "Noticias", "Aire libre",
            "Pública", "Relax", "Religión", "Ciencia", "Series", "Compras", "Deportes",
            "Viajes", "El tiempo", "Otros", "Adultos"
        });
        addCats("pt", catKeys, new String[] {
            "Animação", "Automóveis", "Negócios", "Clássicos", "Comédia", "Culinária", "Cultura",
            "Documentários", "Educação", "Entretenimento", "Família", "Geral", "Interativo",
            "Infantil", "Legislativo", "Estilo de vida", "Filmes", "Música", "Notícias", "Ao ar livre",
            "Pública", "Relax", "Religião", "Ciência", "Séries", "Compras", "Esportes",
            "Viagens", "Clima", "Outros", "Adultos"
        });
        addCats("fr", catKeys, new String[] {
            "Animation", "Auto", "Affaires", "Classiques", "Comédie", "Cuisine", "Culture",
            "Documentaires", "Éducation", "Divertissement", "Famille", "Général", "Interactif",
            "Jeunesse", "Législatif", "Style de vie", "Films", "Musique", "Actualités", "Plein air",
            "Publique", "Détente", "Religion", "Science", "Séries", "Shopping", "Sports",
            "Voyages", "Météo", "Autres", "Adultes"
        });
        addCats("it", catKeys, new String[] {
            "Animazione", "Motori", "Affari", "Classici", "Commedia", "Cucina", "Cultura",
            "Documentari", "Educazione", "Intrattenimento", "Famiglia", "Generale", "Interattivo",
            "Bambini", "Istituzionale", "Stile di vita", "Film", "Musica", "Notizie", "Aria aperta",
            "Pubblica", "Relax", "Religione", "Scienza", "Serie", "Shopping", "Sport",
            "Viaggi", "Meteo", "Altri", "Adulti"
        });
        addCats("de", catKeys, new String[] {
            "Animation", "Auto", "Wirtschaft", "Klassiker", "Komödie", "Kochen", "Kultur",
            "Dokumentationen", "Bildung", "Unterhaltung", "Familie", "Allgemein", "Interaktiv",
            "Kinder", "Politik", "Lifestyle", "Filme", "Musik", "Nachrichten", "Outdoor",
            "Öffentlich", "Entspannung", "Religion", "Wissenschaft", "Serien", "Shopping", "Sport",
            "Reisen", "Wetter", "Sonstige", "Erwachsene"
        });
        addCats("ca", catKeys, new String[] {
            "Animació", "Motor", "Negocis", "Clàssics", "Comèdia", "Cuina", "Cultura",
            "Documentals", "Educació", "Entreteniment", "Família", "General", "Interactiu",
            "Infantil", "Institucional", "Estil de vida", "Pel·lícules", "Música", "Notícies", "Aire lliure",
            "Pública", "Relax", "Religió", "Ciència", "Sèries", "Compres", "Esports",
            "Viatges", "El temps", "Altres", "Adults"
        });
    }

    private static void addLang(String code, String[] vals) {
        Map<String, String> m = new HashMap<>(KEYS.length * 2);
        for (int i = 0; i < KEYS.length && i < vals.length; i++) m.put(KEYS[i], vals[i]);
        DICT.put(code, m);
    }

    private static void addCats(String code, String[] keys, String[] vals) {
        Map<String, String> m = new HashMap<>(keys.length * 2);
        for (int i = 0; i < keys.length && i < vals.length; i++) m.put(keys[i], vals[i]);
        CAT_DICT.put(code, m);
    }

    static void init(Context c) {
        SharedPreferences prefs = c.getSharedPreferences("iptv", Context.MODE_PRIVATE);
        setLanguage(prefs.getString("ui_lang", "en"));
    }

    static void setLanguage(String prefCode) {
        String code = prefCode;
        if (code == null || code.isEmpty()) {
            code = "en";
        } else if ("auto".equals(code)) {
            code = Locale.getDefault().getLanguage();
        }
        if (!DICT.containsKey(code)) {
            code = "en";
        }
        activeLang = code;
    }

    static String currentLang() { return activeLang; }

    static String tr(String key) {
        Map<String, String> m = DICT.get(activeLang);
        if (m != null) {
            String v = m.get(key);
            if (v != null) return v;
        }
        Map<String, String> en = DICT.get("en");
        String fallback = en != null ? en.get(key) : null;
        return fallback != null ? fallback : key;
    }

    static String category(String rawKey) {
        if (rawKey == null) return tr("other");
        String low = rawKey.trim().toLowerCase(Locale.ROOT);
        Map<String, String> m = CAT_DICT.get(activeLang);
        if (m != null && m.containsKey(low)) return m.get(low);
        Map<String, String> en = CAT_DICT.get("en");
        if (en != null && en.containsKey(low)) return en.get(low);
        return rawKey.trim();
    }
}
