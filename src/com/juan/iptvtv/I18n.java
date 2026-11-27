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
        "opt_title", "opt_quality", "opt_q_auto", "opt_q_2160", "opt_q_1440", "opt_q_1080", "opt_q_720", "opt_q_480", "opt_q_360",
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
        "opt_cat_default", "opt_cat_custom", "opt_test_btn", "opt_testing", "opt_test_ok", "opt_test_fail",
        "sec_fav_added", "sec_fav_removed", "cc_btn", "cc_title", "cc_off", "cc_track",
        "filters", "filter_sections", "filter_sections_title", "filter_sections_sub",
        "select_all", "deselect_all", "profile_label", "profile_default_name",
        "profile_rename", "profile_rename_title", "profile_switched", "profile_renamed",
        "reset_confirm_title", "reset_confirm_msg", "back_exit_toast", "cc_auto_hint"
    };

    private static final Map<String, Map<String, String>> DICT = new HashMap<>();
    private static final Map<String, Map<String, String>> EXTRA_DICT = new HashMap<>();
    private static final Map<String, Map<String, String>> CAT_DICT = new HashMap<>();
    /** Textos revisados (v1.6): tienen prioridad sobre DICT/EXTRA_DICT. */
    private static final Map<String, Map<String, String>> OVERRIDE_DICT = new HashMap<>();

    static {
        addLang("en", new String[] {
            "Active only", "All", "Refresh", "Options", "About", "search channel…",
            "Tap a channel to play   ·   Long press channel or section for favorite",
            "OK / Tap: watch channel   ·   Hold OK or MENU on channel/section: favorite   ·   ◀ ▶: categories / channels",
            "downloading channel list…", "loading channels…", "checking channels… ", " offline",
            " active  ·  ", " offline hidden", "Showing working channels only", "Showing all channels",
            "Playlist updated: ", "Source unavailable. Using default playlist.", "Source unavailable. Keeping cached playlist.",
            "Could not download playlist.\n",
            "Added to favorites: ", "Removed from favorites: ", " channels", " hidden",
            "No favorites yet.\nLong press on a channel to add it.",
            "No channels in this category are working right now.\nOpen «Filters» to show all.",
            "No channels in this category.", "search «", " results", "No results for «",
            "Options & Settings", "Adaptive video quality",
            "Automatic", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK to go fullscreen\nHold OK to close", "OK to swap\nHold OK to close",
            "Default", "Custom URL", "Test", "Testing…", "Connection OK", "No response",
            "Section pinned to favorites: ", "Section removed from favorites: ", "CC", "Subtitles / CC", "Off", "Track ",
            "Filters", "Filter sections", "Filter & reorder sections", "Check visible sections and use ▲ ▼ to reorder",
            "Select all", "Deselect all", "Profile", "Profile ",
            "Rename", "Rename profile", "Active profile: ", "Profile renamed: ",
            "Reset settings", "Reset all settings for this profile to default values?",
            "Press Back again to exit", "Embedded captions (CEA-608/HLS)"
        });

        addLang("es", new String[] {
            "Sólo activos", "Todos", "Actualizar", "Opciones", "Acerca de", "buscar canal…",
            "Toca un canal para reproducir   ·   Mantén pulsado canal o sección para favorito",
            "OK / Toque: ver canal   ·   Mantener OK o MENÚ en canal/sección: favorito   ·   ◀ ▶: categorías / canales",
            "descargando lista de canales…", "cargando canales…", "comprobando canales… ", " sin señal",
            " activos  ·  ", " sin señal ocultos", "Mostrando sólo canales que funcionan", "Mostrando todos los canales",
            "Lista actualizada: ", "Fuente no disponible. Usando lista por defecto.", "Fuente no disponible. Manteniendo lista en caché.",
            "No se pudo descargar la lista.\n",
            "Añadido a favoritos: ", "Quitado de favoritos: ", " canales", " ocultos",
            "Aún no tienes favoritos.\nMantén pulsado sobre un canal para añadirlo.",
            "Ningún canal de esta categoría funciona ahora mismo.\nAbre «Filtros» para verlos todos.",
            "No hay canales en esta categoría.", "búsqueda «", " resultados", "Sin resultados para «",
            "Opciones y configuración", "Calidad de video adaptativa",
            "Automático", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK para pantalla completa\nOK sostenido para cerrar", "OK para intercambiar\nOK sostenido para cerrar",
            "Predeterminado", "URL personalizada", "Prueba", "Probando…", "Conexión OK", "Sin respuesta",
            "Sección fijada en favoritos: ", "Sección quitada de favoritos: ", "CC", "Subtítulos / CC", "Desactivado", "Pista ",
            "Filtros", "Filtrar secciones", "Filtrar y reordenar secciones", "Marca las secciones visibles y usa ▲ ▼ para reordenar",
            "Todas", "Ninguna", "Perfil", "Perfil ",
            "Renombrar", "Renombrar perfil", "Perfil activo: ", "Perfil renombrado: ",
            "Restablecer configuración", "¿Deseas restablecer las opciones de este perfil a sus valores predeterminados?",
            "Presiona Atrás otra vez para salir", "Subtítulos integrados (CEA-608/HLS)"
        });

        addLang("pt", new String[] {
            "Só ativos", "Todos", "Atualizar", "Opções", "Sobre", "buscar canal…",
            "Toque num canal para reproduzir   ·   Segure canal ou seção para favorito",
            "OK / Toque: ver canal   ·   Segurar OK ou MENU em canal/seção: favorito   ·   ◀ ▶: categorias / canais",
            "baixando lista de canais…", "carregando canais…", "verificando canais… ", " sem sinal",
            " ativos  ·  ", " sem sinal ocultos", "Mostrando apenas canais ativos", "Mostrando todos os canais",
            "Lista atualizada: ", "Fonte indisponível. Usando lista padrão.", "Fonte indisponível. Mantendo lista em cache.",
            "Não foi possível baixar a lista.\n",
            "Adicionado aos favoritos: ", "Removido dos favoritos: ", " canais", " ocultos",
            "Ainda não tem favoritos.\nSegure sobre um canal para adicioná-lo.",
            "Nenhum canal desta categoria funciona agora.\nAbra «Filtros» para ver todos.",
            "Não há canais nesta categoria.", "busca «", " resultados", "Sem resultados para «",
            "Opções e configuração", "Qualidade de vídeo adaptativa",
            "Automático", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK para tela cheia\nOK segurado para fechar", "OK para trocar\nOK segurado para fechar",
            "Padrão", "URL personalizada", "Teste", "Testando…", "Conexão OK", "Sem resposta",
            "Seção fixada nos favoritos: ", "Seção removida dos favoritos: ", "CC", "Legendas / CC", "Desativado", "Faixa ",
            "Filtros", "Filtrar seções", "Filtrar e reordenar seções", "Marque as seções visíveis e use ▲ ▼ para reordenar",
            "Todas", "Nenhuma", "Perfil", "Perfil ",
            "Renomear", "Renomear perfil", "Perfil ativo: ", "Perfil renomeado: ",
            "Restaurar configuração", "Deseja restaurar as opções deste perfil para os valores padrão?",
            "Pressione Voltar novamente para sair", "Legendas integradas (CEA-608/HLS)"
        });

        addLang("fr", new String[] {
            "Actifs seuls", "Tous", "Actualiser", "Options", "À propos", "rechercher une chaîne…",
            "Touchez une chaîne pour lire   ·   Appui long sur chaîne ou section pour favori",
            "OK / Toucher : voir chaîne   ·   Maintenir OK ou MENU sur chaîne/section : favori   ·   ◀ ▶ : catégories / chaînes",
            "téléchargement de la liste…", "chargement des chaînes…", "vérification des chaînes… ", " hors ligne",
            " actifs  ·  ", " hors ligne masqués", "Affichage des chaînes actives uniquement", "Affichage de toutes les chaînes",
            "Liste mise à jour : ", "Source indisponible. Utilisation de la liste par défaut.", "Source indisponible. Liste en cache conservée.",
            "Impossible de télécharger la liste.\n",
            "Ajouté aux favoris : ", "Retiré des favoris : ", " chaînes", " masquées",
            "Aucun favori pour le moment.\nMaintenez appuyé sur une chaîne pour l'ajouter.",
            "Aucune chaîne de cette catégorie ne fonctionne actuellement.",
            "Aucune chaîne dans cette catégorie.", "recherche «", " résultats", "Aucun résultat pour «",
            "Options et configuration", "Qualité vidéo adaptative",
            "Automatique", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK pour plein écran\nOK maintenu pour fermer", "OK pour échanger\nOK maintenu pour fermer",
            "Par défaut", "URL personnalisée", "Test", "Test en cours…", "Connexion OK", "Aucune réponse",
            "Section épinglée aux favoris : ", "Section retirée des favoris : ", "CC", "Sous-titres / CC", "Désactivé", "Piste ",
            "Filtres", "Filtrer les sections", "Filtrer et réorganiser les sections", "Cochez les sections visibles et utilisez ▲ ▼ pour réorganiser",
            "Toutes", "Aucune", "Profil", "Profil ",
            "Renommer", "Renommer le profil", "Profil actif : ", "Profil renommé : ",
            "Réinitialiser", "Réinitialiser les options de ce profil aux valeurs par défaut ?",
            "Appuyez à nouveau sur Retour pour quitter", "Sous-titres intégrés (CEA-608/HLS)"
        });

        addLang("it", new String[] {
            "Solo attivi", "Tutti", "Aggiorna", "Opzioni", "Info", "cerca canale…",
            "Tocca un canale per riprodurre   ·   Tieni premuto canale o sezione per preferito",
            "OK / Tocca: guarda canale   ·   Tieni OK o MENU su canale/sezione: preferito   ·   ◀ ▶: categorie / canali",
            "scaricamento lista canali…", "caricamento canali…", "verifica canali… ", " senza segnale",
            " attivi  ·  ", " senza segnale nascosti", "Mostrando solo i canali funzionanti", "Mostrando tutti i canali",
            "Lista aggiornata: ", "Fonte non disponibile. Uso lista predefinita.", "Fonte non disponibile. Uso lista in cache.",
            "Impossibile scaricare la lista.\n",
            "Aggiunto ai preferiti: ", "Rimosso dai preferiti: ", " canali", " nascosti",
            "Ancora nessun preferito.\nTieni premuto su un canale per aggiungerlo.",
            "Nessun canale di questa categoria funziona al momento.",
            "Nessun canale in questa categoria.", "ricerca «", " risultati", "Nessun risultato per «",
            "Opzioni e configurazione", "Qualità video adattiva",
            "Automatico", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK per schermo intero\nOK tenuto per chiudere", "OK per scambiare\nOK tenuto per chiudere",
            "Predefinito", "URL personalizzato", "Test", "Verifica…", "Connessione OK", "Nessuna risposta",
            "Sezione aggiunta ai preferiti: ", "Sezione rimossa dai preferiti: ", "CC", "Sottotitoli / CC", "Disattivato", "Traccia ",
            "Filtri", "Filtra sezioni", "Filtra e riordina sezioni", "Seleziona le sezioni visibili e usa ▲ ▼ per riordinare",
            "Tutte", "Nessuna", "Profilo", "Profilo ",
            "Rinomina", "Rinomina profilo", "Profilo attivo: ", "Profilo rinominato: ",
            "Ripristina", "Ripristinare le impostazioni di questo profilo ai valori predefiniti?",
            "Premi di nuovo Indietro per uscire", "Sottotitoli integrati (CEA-608/HLS)"
        });

        addLang("de", new String[] {
            "Nur aktive", "Alle", "Aktualisieren", "Optionen", "Über", "Kanal suchen…",
            "Tippen zum Abspielen   ·   Kanal oder Bereich gedrückt halten für Favorit",
            "OK / Tippen: Kanal ansehen   ·   OK halten / MENÜ auf Kanal/Bereich: Favorit   ·   ◀ ▶: Kategorien / Kanäle",
            "Kanalliste wird heruntergeladen…", "Kanäle werden geladen…", "Kanäle werden geprüft… ", " kein Signal",
            " aktiv  ·  ", " ohne Signal ausgeblendet", "Nur funktionierende Kanäle", "Alle Kanäle anzeigen",
            "Liste aktualisiert: ", "Quelle nicht verfügbar. Standardliste wird verwendet.", "Quelle nicht verfügbar. Cache wird verwendet.",
            "Liste konnte nicht geladen werden.\n",
            "Zu Favoriten hinzugefügt: ", "Aus Favoriten entfernt: ", " Kanäle", " ausgeblendet",
            "Noch keine Favoriten.\nHalte einen Kanal gedrückt, um ihn hinzuzufügen.",
            "Kein Kanal in dieser Kategorie funktioniert derzeit.",
            "Keine Kanäle in dieser Kategorie.", "Suche «", " Ergebnisse", "Keine Ergebnisse für «",
            "Optionen & Einstellungen", "Adaptive Videoqualität",
            "Automatisch", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK für Vollbild\nOK halten zum Schließen", "OK zum Tauschen\nOK halten zum Schließen",
            "Standard", "Benutzerdefinierte URL", "Test", "Prüfe…", "Verbindung OK", "Keine Antwort",
            "Kategorie als Favorit angeheftet: ", "Kategorie aus Favoriten entfernt: ", "CC", "Untertitel / CC", "Deaktiviert", "Spur ",
            "Filter", "Bereiche filtern", "Bereiche filtern & sortieren", "Sichtbare Bereiche wählen und mit ▲ ▼ sortieren",
            "Alle", "Keine", "Profil", "Profil ",
            "Umbenennen", "Profil umbenennen", "Aktives Profil: ", "Profil umbenannt: ",
            "Zurücksetzen", "Alle Einstellungen dieses Profils auf Standard zurücksetzen?",
            "Erneut Zurück drücken zum Beenden", "Integrierte Untertitel (CEA-608/HLS)"
        });

        addLang("ca", new String[] {
            "Només actius", "Tots", "Actualitzar", "Opcions", "Quant a", "cercar canal…",
            "Toca un canal per reproduir   ·   Mantén premut canal o secció per a favorit",
            "OK / Toc: veure canal   ·   Mantenir OK o MENÚ en canal/secció: favorit   ·   ◀ ▶: categories / canals",
            "baixant llista de canals…", "carregant canals…", "comprovant canals… ", " sense senyal",
            " actius  ·  ", " sense senyal ocults", "Mostrant només canals que funcionen", "Mostrant tots els canals",
            "Llista actualitzada: ", "Font no disponible. Usant llista per defecte.", "Font no disponible. Mantenint llista en memòria.",
            "No s'ha pogut baixar la llista.\n",
            "Afegit a favorits: ", "Eliminat de favorits: ", " canals", " ocults",
            "Encara no tens favorits.\nMantén premut sobre un canal per afegir-lo.",
            "Cap canal d'aquesta categoria funciona ara mateix.",
            "No hi ha canals en aquesta categoria.", "cerca «", " resultats", "Sense resultats per a «",
            "Opcions i configuració", "Qualitat de vídeo adaptativa",
            "Automàtic", "4K (2160p)", "2K (1440p)", "1080p (FHD)", "720p (HD)", "480p (SD)", "360p",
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
            "PiP", "OK per a pantalla completa\nOK mantingut per tancar", "OK per intercanviar\nOK mantingut per tancar",
            "Predeterminat", "URL personalitzada", "Prova", "Provant…", "Connexió OK", "Sense resposta",
            "Secció fixada a favorits: ", "Secció treta de favorits: ", "CC", "Subtítols / CC", "Desactivat", "Pista ",
            "Filtres", "Filtrar seccions", "Filtrar i reordenar seccions", "Marca les seccions visibles i usa ▲ ▼ per reordenar",
            "Totes", "Cap", "Perfil", "Perfil ",
            "Reanomenar", "Reanomenar perfil", "Perfil actiu: ", "Perfil reanomenat: ",
            "Restablir configuració", "Vols restablir les opcions d'aquest perfil als valors predeterminats?",
            "Prem Enrere una altra vegada per sortir", "Subtítols integrats (CEA-608/HLS)"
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

        String[] extraKeys = {
            "favs_group", "tab_general", "tab_playback", "tab_advanced",
            "profile_add", "profile_delete", "profile_deleted", "profile_delete_confirm",
            "ui_size_label", "ui_size_small", "ui_size_normal", "ui_size_large", "ui_size_xlarge",
            "auto_pip_label", "cc_default_label", "enabled", "disabled",
            "opt_show_only_active",
            "hint_profile", "hint_ui_lang", "hint_ui_size", "hint_iptv_catalog",
            "hint_auto_pip", "hint_quality", "hint_cc",
            "hint_only_active", "hint_auto_hide_dead", "hint_favs_top",
            "hint_about", "hint_reset_section", "hint_close",
            "reset_section_confirm", "reset_filters_confirm",
            "reset_all_btn", "reset_all_title", "reset_all_warn", "toast_reset_all",
            "side_close_hint_text", "audio_lang_btn", "audio_lang_title", "cc_unavailable"
        };
        addExtra("en", extraKeys, new String[] {
            "Favorites", "General", "Playback", "Advanced",
            "+", "Delete", "Profile deleted", "Delete the current profile and all its preferences?",
            "Interface size", "Small", "Normal", "Large", "Extra large",
            "Automatic PiP on exit", "Closed Captions (CC)", "Enabled", "Disabled",
            "Show active channels only",
            "Profiles store your favorite channels, section order, catalog, and language independently.",
            "Changes the display language of menus, categories, and notifications across the app.",
            "Scales the user interface dimensions and text size (0.8x, 1.0x, 1.1x, 1.25x).",
            "Choose an IPTV language catalog or uncheck Default to enter a custom M3U playlist URL.",
            "Automatically keeps the current channel playing in Picture-in-Picture when returning to the menu.",
            "Selects the preferred video resolution when a channel provides multiple HLS quality streams.",
            "Enables or disables Closed Captions (subtitles) by default when available in a channel.",
            "Hides channels that have not responded during the signal check so only working channels appear.",
            "Automatically verifies channel signal in the background and hides offline streams.",
            "Places your favorite channels at the very top of every category and search result.",
            "Displays application version, source repository link, and full factory reset option.",
            "Restores only the settings in the currently visible section to their default values.",
            "Saves changes and closes the settings window.",
            "Reset the settings in this section to their default values?",
            "Reset all section filters and custom ordering to their default values?",
            "RESET ALL", "Reset all preferences",
            "WARNING: This will permanently reset ALL profiles, favorites, custom URLs, and preferences of the entire application to factory defaults.",
            "All application preferences have been reset",
            "Press ⭤ to close", "Language", "Audio language", "No subtitles available on this channel"
        });
        addExtra("es", extraKeys, new String[] {
            "Favoritos", "General", "Reproducción", "Avanzado",
            "+", "Eliminar", "Perfil eliminado", "¿Eliminar el perfil actual y todas sus preferencias?",
            "Tamaño de la interfaz", "Pequeño", "Normal", "Grande", "Extra grande",
            "PiP automático al salir", "Subtítulos (CC)", "Activado", "Desactivado",
            "Mostrar sólo canales activos",
            "El perfil guardará tus preferencias, canales favoritos, orden de secciones, catálogo e idioma de forma independiente.",
            "Cambia el idioma de los menús, secciones y notificaciones de toda la aplicación.",
            "Ajusta proporcionalmente los tamaños de la interfaz (0.8x, 1.0x, 1.1x, 1.25x).",
            "Selecciona el catálogo de canales IPTV predeterminado por idioma o desmarca Predeterminado para usar una URL M3U propia.",
            "Al salir del reproductor hacia el menú principal, mantiene el canal activo en una ventana flotante (PiP).",
            "Elige la resolución de video preferida cuando el canal ofrece múltiples calidades de transmisión.",
            "Activa o desactiva los subtítulos (Closed Captions) por defecto cuando el canal disponga de ellos.",
            "Muestra únicamente los canales que tienen señal activa, ocultando los que no responden.",
            "Comprueba en segundo plano el estado de los canales y oculta automáticamente los que no tienen señal.",
            "Coloca tus canales marcados como favoritos al principio de todas las categorías y búsquedas.",
            "Muestra la información de la aplicación, enlace al repositorio y la opción de restablecimiento total.",
            "Restablece únicamente las opciones de la sección visible actualmente a sus valores por defecto.",
            "Cierra la ventana actual.",
            "¿Deseas restablecer las opciones de esta sección a sus valores predeterminados?",
            "¿Deseas restablecer el filtro y orden de todas las secciones a sus valores predeterminados?",
            "RESTABLECER TODO", "Restablecer todas las preferencias",
            "ADVERTENCIA: Se borrarán y restablecerán TODAS las preferencias, perfiles, favoritos y listas personalizadas de toda la aplicación.",
            "Se han restablecido todas las preferencias de la aplicación",
            "Presiona ⭤ para cerrar", "Idioma", "Idioma de audio", "No hay subtítulos disponibles en este canal"
        });
        addExtra("pt", extraKeys, new String[] {
            "Favoritos", "Geral", "Reprodução", "Avançado",
            "+", "Excluir", "Perfil excluído", "Excluir o perfil atual e todas as suas preferências?",
            "Tamanho da interface", "Pequeno", "Normal", "Grande", "Extra grande",
            "PiP automático ao sair", "Legendas (CC)", "Ativado", "Desativado",
            "Mostrar apenas canais ativos",
            "O perfil salvará suas preferências, canais favoritos, catálogo e idioma de forma independente.",
            "Altera o idioma dos menus, categorias e notificações do aplicativo.",
            "Ajusta proporcionalmente os tamanhos da interface (0.8x, 1.0x, 1.1x, 1.25x).",
            "Selecione o catálogo IPTV padrão ou desmarque Padrão para usar uma URL M3U personalizada.",
            "Mantém o canal atual em Picture-in-Picture automaticamente ao voltar para o menu.",
            "Define a resolução de vídeo preferida quando o canal oferece múltiplas qualidades.",
            "Ativa ou desativa as legendas (CC) por padrão quando disponíveis no canal.",
            "Mostra apenas os canais com sinal ativo, ocultando os que estão fora do ar.",
            "Verifica automaticamente o sinal dos canais em segundo plano e oculta os inativos.",
            "Coloca seus canais favoritos no topo de todas as listas e buscas.",
            "Exibe informações do aplicativo, repositório e opção de restauração completa.",
            "Restaura apenas as configurações da seção visível para os valores padrão.",
            "Salva as alterações e fecha a janela de configurações.",
            "Deseja restaurar as opções desta seção para os valores padrão?",
            "Deseja restaurar os filtros e a ordem de todas as seções?",
            "RESTAURAR TUDO", "Restaurar todas as preferências",
            "AVISO: Isso redefinirá TODOS os perfis, favoritos e preferências do aplicativo para o padrão de fábrica.",
            "Todas as preferências do aplicativo foram restauradas",
            "Pressione ⭤ para fechar", "Idioma", "Idioma do áudio", "Sem legendas disponíveis neste canal"
        });
        addExtra("fr", extraKeys, new String[] {
            "Favoris", "Général", "Lecture", "Avancé",
            "+", "Supprimer", "Profil supprimé", "Supprimer le profil actuel et toutes ses préférences ?",
            "Taille de l'interface", "Petit", "Normal", "Grand", "Très grand",
            "PiP automatique à la sortie", "Sous-titres (CC)", "Activé", "Désactivé",
            "Afficher uniquement les chaînes actives",
            "Le profil enregistrera vos préférences, chaînes favorites, catalogue et langue séparément.",
            "Change la langue d'affichage des menus, catégories et notifications.",
            "Ajuste proportionnellement la taille de l'interface (0.8x, 1.0x, 1.1x, 1.25x).",
            "Choisissez un catalogue IPTV par défaut ou décochez Par défaut pour saisir une URL M3U.",
            "Garde automatiquement la chaîne en cours en mode PiP lors du retour au menu.",
            "Sélectionne la résolution vidéo préférée lorsque plusieurs qualités sont disponibles.",
            "Active ou désactive les sous-titres (CC) par défaut lorsqu'ils sont disponibles.",
            "Affiche uniquement les chaînes ayant un signal actif.",
            "Vérifie automatiquement le signal en arrière-plan et masque les chaînes hors ligne.",
            "Place vos chaînes favorites en haut de toutes les listes.",
            "Affiche les informations de l'application et la réinitialisation complète.",
            "Réinitialise uniquement les options de la section affichée aux valeurs par défaut.",
            "Enregistre et ferme les options.",
            "Réinitialiser les options de cette section aux valeurs par défaut ?",
            "Réinitialiser le filtre et l'ordre des sections aux valeurs par défaut ?",
            "TOUT RÉINITIALISER", "Réinitialiser toutes les préférences",
            "ATTENTION : Toutes les préférences, profils et favoris de l'application seront définitivement réinitialisés.",
            "Toutes les préférences de l'application ont été réinitialisées",
            "Appuyez sur ⭤ pour fermer", "Langue", "Langue audio", "Aucun sous-titre disponible sur cette chaîne"
        });
        addExtra("it", extraKeys, new String[] {
            "Preferiti", "Generale", "Riproduzione", "Avanzate",
            "+", "Elimina", "Profilo eliminato", "Eliminare il profilo attuale e tutte le sue preferenze?",
            "Dimensione interfaccia", "Piccolo", "Normale", "Grande", "Extra grande",
            "PiP automatico all'uscita", "Sottotitoli (CC)", "Attivato", "Disattivato",
            "Mostra solo canali attivi",
            "Il profilo salverà le tue preferenze, i canali preferiti, il catalogo e la lingua.",
            "Cambia la lingua dei menu, delle categorie e delle notifiche.",
            "Scala le dimensioni dell'interfaccia utente (0.8x, 1.0x, 1.1x, 1.25x).",
            "Scegli un catalogo IPTV o deseleziona Predefinito per inserire un URL M3U personalizzato.",
            "Mantiene automaticamente il canale in riproduzione in PiP quando torni al menu.",
            "Seleziona la risoluzione video preferita quando sono disponibili più qualità.",
            "Attiva o disattiva i sottotitoli (CC) per impostazione predefinita.",
            "Mostra solo i canali funzionanti con segnale attivo.",
            "Verifica automaticamente i canali in background e nasconde quelli senza segnale.",
            "Mostra i canali preferiti in cima a tutte le liste.",
            "Mostra le informazioni sull'app e l'opzione di ripristino totale.",
            "Ripristina solo le opzioni della sezione visibile ai valori predefiniti.",
            "Salva e chiude le impostazioni.",
            "Ripristinare le opzioni di questa sezione ai valori predefiniti?",
            "Ripristinare i filtri e l'ordine delle sezioni ai valori predefiniti?",
            "RIPRISTINA TUTTO", "Ripristina tutte le preferenze",
            "ATTENZIONE: Tutte le preferenze, i profili e i preferiti dell'applicazione verranno ripristinati.",
            "Tutte le preferenze dell'app sono state ripristinate",
            "Premi ⭤ per chiudere", "Lingua", "Lingua audio", "Nessun sottotitolo disponibile su questo canale"
        });
        addExtra("de", extraKeys, new String[] {
            "Favoriten", "Allgemein", "Wiedergabe", "Erweitert",
            "+", "Löschen", "Profil gelöscht", "Aktuelles Profil und alle Einstellungen löschen?",
            "Oberflächengröße", "Klein", "Normal", "Groß", "Extra groß",
            "Automatisches PiP beim Verlassen", "Untertitel (CC)", "Aktiviert", "Deaktiviert",
            "Nur aktive Kanäle anzeigen",
            "Das Profil speichert Ihre Einstellungen, Favoriten, Katalog und Sprache separat.",
            "Ändert die Anzeigesprache von Menüs, Kategorien und Hinweisen.",
            "Skaliert die Größe der Benutzeroberfläche (0.8x, 1.0x, 1.1x, 1.25x).",
            "Wählen Sie einen IPTV-Katalog oder deaktivieren Sie Standard für eine eigene M3U-URL.",
            "Behält den aktuellen Kanal beim Wechsel ins Menü automatisch im PiP-Fenster bei.",
            "Wählt die bevorzugte Videoauflösung bei mehreren verfügbaren Streams.",
            "Aktiviert oder deaktiviert Untertitel (CC) standardmäßig.",
            "Zeigt nur funktionierende Kanäle mit aktivem Signal an.",
            "Prüft Kanäle automatisch im Hintergrund und blendet inaktive aus.",
            "Zeigt Favoriten in allen Listen ganz oben an.",
            "Zeigt App-Informationen und die vollständige Zurücksetzung an.",
            "Setzt nur die Einstellungen des aktuell sichtbaren Bereichs zurück.",
            "Schließt das Einstellungsmenü.",
            "Einstellungen in diesem Bereich auf Standardwerte zurücksetzen?",
            "Filter und Sortierung aller Bereiche zurücksetzen?",
            "ALLES ZURÜCKSETZEN", "Alle Einstellungen zurücksetzen",
            "WARNUNG: Hiermit werden ALLE Profile, Favoriten und Einstellungen der gesamten App unwiderruflich zurückgesetzt.",
            "Alle App-Einstellungen wurden zurückgesetzt",
            "Drücke ⭤ zum Schließen", "Sprache", "Audiosprache", "Keine Untertitel für diesen Kanal verfügbar"
        });
        addExtra("ca", extraKeys, new String[] {
            "Favorits", "General", "Reproducció", "Avançat",
            "+", "Eliminar", "Perfil eliminat", "Vols eliminar el perfil actual i totes les seves preferències?",
            "Mida de la interfície", "Petit", "Normal", "Gran", "Extra gran",
            "PiP automàtic en sortir", "Subtítols (CC)", "Activat", "Desactivat",
            "Mostrar només canals actius",
            "El perfil desarà les teves preferències, canals favorits, catàleg i idioma de forma independent.",
            "Canvia l'idioma dels menús, seccions i notificacions de l'aplicació.",
            "Ajusta proporcionalment les mides de la interfície (0.8x, 1.0x, 1.1x, 1.25x).",
            "Selecciona el catàleg IPTV predeterminat o desmarca Predeterminat per usar una URL M3U pròpia.",
            "En sortir al menú principal, manté el canal actiu en finestra flotant (PiP).",
            "Tria la resolució de vídeo preferida quan el canal ofereix múltiples qualitats.",
            "Activa o desactiva els subtítols (CC) per defecte quan estiguin disponibles.",
            "Mostra únicament els canals que funcionen amb senyal actiu.",
            "Comprova en segon pla l'estat dels canals i amaga els que no tenen senyal.",
            "Col·loca els teus canals favorits a dalt de tot en totes les llistes.",
            "Mostra la informació de l'aplicació i l'opció de restabliment total.",
            "Restableix únicament les opcions de la secció visible actualment.",
            "Tanca el menú de configuració.",
            "Vols restablir les opcions d'aquesta secció als valors predeterminats?",
            "Vols restablir el filtre i l'ordre de totes les seccions?",
            "RESTABLIR TOT", "Restablir totes les preferències",
            "ADVERTÈNCIA: S'esborraran i es restabliran TOTES les preferències, perfils i favorits de tota l'aplicació.",
            "S'han restablert totes les preferències de l'aplicació",
            "Prem ⭤ per tancar", "Idioma", "Idioma d'àudio", "No hi ha subtítols disponibles en aquest canal"
        });

        String[] ovKeys = {
            "opt_title", "partial_audio_modal", "partial_video_modal", "player_btn", "ok_btn",
            "audio_only_persist", "video_only_title", "side_close_hint_text",
            "select_all", "deselect_all",
            "confirm_select_all", "confirm_deselect_all", "profile_add_item",
            "opt_custom_url_label", "custom_url_locked_hint", "hint_custom_url",
            "hint_iptv_catalog", "hint_ui_size", "cc_on_toast", "cc_off_toast", "hint_close",
            "hint_only_active", "hint_auto_hide_dead",
            "reset_general_confirm", "hint_reset_general",
            "hint_filter_section", "hint_filter_reorder", "hint_filter_mark_all",
            "hint_filter_unmark_all", "hint_filter_reset",
            "confirm_replace_selection", "mark_btn", "unmark_btn", "custom_url_empty_fallback_hint",
            "play_err_title", "play_err_modal_hint", "custom_url_disabled_hint",
            "zoom_btn", "zoom_original", "zoom_fill", "zoom_stretch"
        };
        addOverride("en", ovKeys, new String[] {
            "Options",
            "This channel is only sending audio right now, no picture.\n\nThis usually comes from the provider's stream, not from your device or connection. You can keep listening, or try opening it in another player.",
            "This channel is only sending picture right now, no sound.\n\nThis usually comes from the provider's stream, not from your device or connection. You can keep watching, or try opening it in another player.",
            "Open in another player", "Got it",
            "Audio only: the provider isn't sending picture on this channel right now.",
            "No sound", "Press ◀ or ▶ to close",
            "Check all", "Uncheck all",
            "Your current selection will be replaced.",
            "Your current selection will be replaced.",
            "+ Add profile", "Use custom URL",
            "Custom URL mode is on (Advanced). Press OK here to switch back to the catalog.",
            "Load your own M3U playlist from a web address or your local network (e.g. 192.168.1.100:8080/playlist.m3u). While on, the catalog in General is disabled; your URL is remembered if you disable it.",
            "Free public channel catalog from iptv-org, grouped by language.",
            "Adjusts the size of menus, buttons, and text across the app.",
            "Subtitles on", "Subtitles off",
            "Closes the current window.",
            "Shows only channels with an active signal, hiding unresponsive ones. This option does not guarantee that a channel's stream will be available.",
            "Automatically checks channels in the background and hides offline ones. This option does not guarantee that a channel's stream will be available.",
            "Reset General settings to their default values? This will not delete the profile.",
            "Restores General settings to their default values. This will not delete the profile.",
            "Controls whether channels in this category appear in the sidebar and in the All view.",
            "Moves this category up or down to choose its position in the sidebar.",
            "Shows every available category in the sidebar and in All.",
            "Hides all categories at once so you can pick only the ones you want to see.",
            "Shows all categories again, restores the original order, and clears pinned favorite sections.",
            "Your current selection will be replaced",
            "Check", "Uncheck",
            "If no custom URL is entered, this catalog is used by default.",
            "Cannot play this video",
            "You can try opening it in another player or switching channels.",
            "Press OK to enable it.",
            "Zoom", "Original", "Fill", "Stretch"
        });
        addOverride("es", ovKeys, new String[] {
            "Opciones",
            "Este canal sólo está enviando audio en este momento, sin imagen.\n\nNormalmente se debe a la transmisión del proveedor, no a tu dispositivo ni a tu conexión. Puedes seguir escuchándolo o probar a abrirlo en otro reproductor.",
            "Este canal sólo está enviando imagen en este momento, sin sonido.\n\nNormalmente se debe a la transmisión del proveedor, no a tu dispositivo ni a tu conexión. Puedes seguir viéndolo o probar a abrirlo en otro reproductor.",
            "Abrir en otro reproductor", "Entendido",
            "Sólo audio: el proveedor no está enviando imagen en este canal ahora mismo.",
            "Sin sonido", "Presiona ◀ o ▶ para cerrar",
            "Marcar todas", "Desmarcar todas",
            "Se reemplazará tu selección actual",
            "Se reemplazará tu selección actual",
            "+ Añadir perfil", "Usar URL personalizada",
            "El modo URL personalizada está activo en Avanzado. Pulsa OK aquí para volver al catálogo.",
            "Carga tu propia lista M3U desde una dirección web o de tu red local (p. ej. 192.168.1.100:8080/playlist.m3u). Mientras está activo, el catálogo de General queda desactivado; tu URL se recuerda si lo desactivas.",
            "Catálogo público y gratuito de canales de iptv-org, agrupado por idioma.",
            "Ajusta el tamaño de los menús, botones y textos de la aplicación.",
            "Subtítulos activados", "Subtítulos desactivados",
            "Cierra la ventana actual.",
            "Muestra únicamente los canales que tienen señal activa, ocultando los que no responden. Esta opción no garantiza que la transmisión de algún canal esté disponible.",
            "Comprueba en segundo plano el estado de los canales y oculta automáticamente los que no tienen señal. Esta opción no garantiza que la transmisión de algún canal esté disponible.",
            "¿Deseas restablecer las opciones de General a sus valores predeterminados? Esto no eliminará el perfil.",
            "Restablece las opciones de General a sus valores predeterminados. Esto no eliminará el perfil.",
            "Define si los canales de esta categoría aparecen en el menú lateral y en la vista Todos.",
            "Sube o baja esta categoría para decidir en qué posición aparece en la barra lateral.",
            "Muestra todas las categorías disponibles en la barra lateral y en Todos.",
            "Oculta todas las categorías de golpe para elegir luego solo las que quieras ver.",
            "Vuelve a mostrar todas las categorías, recupera el orden original y quita las secciones fijadas con estrella.",
            "Se reemplazará tu selección actual",
            "Marcar", "Desmarcar",
            "Si no hay URL personalizada, se asigna por defecto el de este catálogo.",
            "No se puede reproducir este video",
            "Puedes probar a abrirlo en otro reproductor o cambiar de canal.",
            "Presiona OK para activarlo.",
            "Zoom", "Original", "Rellenar", "Estirar"
        });
        addOverride("pt", ovKeys, new String[] {
            "Opções",
            "Este canal está enviando apenas áudio no momento, sem imagem.\n\nIsso geralmente vem da transmissão do provedor, não do seu aparelho nem da sua conexão. Você pode continuar ouvindo ou tentar abrir em outro player.",
            "Este canal está enviando apenas imagem no momento, sem som.\n\nIsso geralmente vem da transmissão do provedor, não do seu aparelho nem da sua conexão. Você pode continuar assistindo ou tentar abrir em outro player.",
            "Abrir em outro player", "Entendi",
            "Só áudio: o provedor não está enviando imagem neste canal agora.",
            "Sem som", "Pressione ◀ ou ▶ para fechar",
            "Marcar todas", "Desmarcar todas",
            "Sua seleção atual será substituída",
            "Sua seleção atual será substituída",
            "+ Adicionar perfil", "Usar URL personalizada",
            "O modo URL personalizada está ativo em Avançado. Pressione OK aqui para voltar ao catálogo.",
            "Carregue sua própria lista M3U de um endereço web ou da rede local (ex.: 192.168.1.100:8080/playlist.m3u). Enquanto ativo, o catálogo em Geral fica desativado; sua URL é lembrada se você desativar.",
            "Catálogo público e gratuito de canais do iptv-org, agrupado por idioma.",
            "Ajusta o tamanho dos menus, botões e textos do aplicativo.",
            "Legendas ativadas", "Legendas desativadas",
            "Fecha a janela atual.",
            "Mostra apenas os canais com sinal ativo, ocultando os que não respondem. Esta opção não garante que a transmissão de algum canal esteja disponível.",
            "Verifica automaticamente os canais em segundo plano e oculta os inativos. Esta opção não garante que a transmissão de algum canal esteja disponível.",
            "Deseja restaurar as opções de Geral para os valores padrão? Isso não excluirá o perfil.",
            "Restaura as opções de Geral para os valores padrão. Isso não excluirá o perfil.",
            "Define se os canais desta categoria aparecem na barra lateral e em Todos.",
            "Move esta categoria para cima ou para baixo para escolher sua posição na barra lateral.",
            "Exibe todas as categorias disponíveis na barra lateral e em Todos.",
            "Oculta todas as categorias de uma vez para escolher só as que você quer ver.",
            "Volta a exibir todas as categorias, recupera a ordem original e limpa as seções fixadas com estrela.",
            "Sua seleção atual será substituída",
            "Marcar", "Desmarcar",
            "Se não houver URL personalizada, este catálogo é usado por padrão.",
            "Não é possível reproduzir este vídeo",
            "Você pode tentar abrir em outro player ou trocar de canal.",
            "Pressione OK para ativá-lo.",
            "Zoom", "Original", "Preencher", "Esticar"
        });
        addOverride("fr", ovKeys, new String[] {
            "Options",
            "Cette chaîne n'envoie que le son pour le moment, sans image.\n\nCela vient généralement du flux du fournisseur, pas de votre appareil ni de votre connexion. Vous pouvez continuer à écouter ou essayer un autre lecteur.",
            "Cette chaîne n'envoie que l'image pour le moment, sans son.\n\nCela vient généralement du flux du fournisseur, pas de votre appareil ni de votre connexion. Vous pouvez continuer à regarder ou essayer un autre lecteur.",
            "Ouvrir dans un autre lecteur", "Compris",
            "Son uniquement : le fournisseur n'envoie pas d'image sur cette chaîne pour le moment.",
            "Sans son", "Appuyez sur ◀ ou ▶ pour fermer",
            "Tout cocher", "Tout décocher",
            "Votre sélection actuelle sera remplacée",
            "Votre sélection actuelle sera remplacée",
            "+ Ajouter un profil", "Utiliser une URL personnalisée",
            "Le mode URL personnalisée est actif (Avancé). Appuyez sur OK ici pour revenir au catalogue.",
            "Chargez votre propre liste M3U depuis une adresse web ou le réseau local (ex. 192.168.1.100:8080/playlist.m3u). Tant qu'il est actif, le catalogue de Général est désactivé ; votre URL est conservée si vous le désactivez.",
            "Catalogue public et gratuit de chaînes iptv-org, classé par langue.",
            "Ajuste la taille des menus, des boutons et des textes de l'application.",
            "Sous-titres activés", "Sous-titres désactivés",
            "Ferme la fenêtre actuelle.",
            "Affiche uniquement les chaînes ayant un signal actif. Cette option ne garantit pas que la diffusion d'une chaîne soit disponible.",
            "Vérifie automatiquement le signal en arrière-plan et masque les chaînes hors ligne. Cette option ne garantit pas que la diffusion d'une chaîne soit disponible.",
            "Réinitialiser les options de Général aux valeurs par défaut ? Cela ne supprimera pas le profil.",
            "Réinitialise les options de Général aux valeurs par défaut. Cela ne supprimera pas le profil.",
            "Détermine si les chaînes de cette catégorie apparaissent dans la barre latérale et dans Tous.",
            "Déplace cette catégorie vers le haut ou le bas pour choisir sa position dans la barre latérale.",
            "Affiche toutes les catégories disponibles dans la barre latérale et dans Tous.",
            "Masque toutes les catégories d'un coup pour choisir ensuite uniquement celles à afficher.",
            "Réaffiche toutes les catégories, rétablit l'ordre initial et retire les sections épinglées.",
            "Votre sélection actuelle sera remplacée",
            "Cocher", "Décocher",
            "Si aucune URL personnalisée n'est saisie, ce catalogue est utilisé par défaut.",
            "Impossible de lire cette vidéo",
            "Vous pouvez essayer de l'ouvrir dans un autre lecteur ou changer de chaîne.",
            "Appuyez sur OK pour l'activer.",
            "Zoom", "Original", "Remplir", "Étirer"
        });
        addOverride("it", ovKeys, new String[] {
            "Opzioni",
            "Questo canale sta trasmettendo solo audio al momento, senza immagine.\n\nDi solito dipende dalla trasmissione del fornitore, non dal tuo dispositivo né dalla tua connessione. Puoi continuare ad ascoltare o provare un altro lettore.",
            "Questo canale sta trasmettendo solo immagini al momento, senza audio.\n\nDi solito dipende dalla trasmissione del fornitore, non dal tuo dispositivo né dalla tua connessione. Puoi continuare a guardare o provare un altro lettore.",
            "Apri in un altro lettore", "Ho capito",
            "Solo audio: il fornitore non sta inviando immagini su questo canale al momento.",
            "Senza audio", "Premi ◀ o ▶ per chiudere",
            "Seleziona tutte", "Deseleziona tutte",
            "La selezione attuale verrà sostituita",
            "La selezione attuale verrà sostituita",
            "+ Aggiungi profilo", "Usa URL personalizzato",
            "La modalità URL personalizzato è attiva (Avanzate). Premi OK qui per tornare al catalogo.",
            "Carica la tua lista M3U da un indirizzo web o dalla rete locale (es. 192.168.1.100:8080/playlist.m3u). Finché è attivo, il catalogo in Generale è disattivato; il tuo URL viene ricordato se lo disattivi.",
            "Catalogo pubblico e gratuito di canali iptv-org, diviso per lingua.",
            "Regola la dimensione di menu, pulsanti e testi dell'applicazione.",
            "Sottotitoli attivati", "Sottotitoli disattivati",
            "Chiude la finestra corrente.",
            "Mostra solo i canali funzionanti con segnale attivo. Questa opzione non garantisce che la trasmissione di un canale sia disponibile.",
            "Verifica automaticamente i canali in background e nasconde quelli senza segnale. Questa opzione non garantisce che la trasmissione di un canale sia disponibile.",
            "Ripristinare le opzioni di Generale ai valori predefiniti? Questo non eliminerà il profilo.",
            "Ripristina le opzioni di Generale ai valori predefiniti. Questo non eliminerà il profilo.",
            "Definisce se i canali di questa categoria appaiono nella barra laterale e in Tutti.",
            "Sposta questa categoria su o giù per scegliere la sua posizione nella barra laterale.",
            "Mostra tutte le categorie disponibili nella barra laterale e in Tutti.",
            "Nasconde tutte le categorie in una volta per scegliere poi solo quelle che vuoi vedere.",
            "Mostra di nuovo tutte le categorie, ripristina l'ordine originale e rimuove le sezioni fissate.",
            "La selezione attuale verrà sostituita",
            "Seleziona", "Deseleziona",
            "Se non è presente un URL personalizzato, viene usato questo catalogo per impostazione predefinita.",
            "Impossibile riprodurre questo video",
            "Puoi provare ad aprirlo in un altro lettore o cambiare canale.",
            "Premi OK per attivarlo.",
            "Zoom", "Originale", "Riempi", "Adatta"
        });
        addOverride("de", ovKeys, new String[] {
            "Optionen",
            "Dieser Kanal sendet gerade nur Ton, kein Bild.\n\nDas liegt meist am Stream des Anbieters, nicht an deinem Gerät oder deiner Verbindung. Du kannst weiter zuhören oder einen anderen Player ausprobieren.",
            "Dieser Kanal sendet gerade nur Bild, keinen Ton.\n\nDas liegt meist am Stream des Anbieters, nicht an deinem Gerät oder deiner Verbindung. Du kannst weiterschauen oder einen anderen Player ausprobieren.",
            "In anderem Player öffnen", "Verstanden",
            "Nur Ton: Der Anbieter sendet auf diesem Kanal gerade kein Bild.",
            "Kein Ton", "◀ oder ▶ drücken zum Schließen",
            "Alle markieren", "Alle abwählen",
            "Deine aktuelle Auswahl wird ersetzt",
            "Deine aktuelle Auswahl wird ersetzt",
            "+ Profil hinzufügen", "Eigene URL verwenden",
            "Der Modus Eigene URL ist aktiv (Erweitert). Drücke hier OK, um zum Katalog zurückzukehren.",
            "Lade deine eigene M3U-Liste von einer Webadresse oder aus dem Heimnetz (z. B. 192.168.1.100:8080/playlist.m3u). Solange aktiv, ist der Katalog unter Allgemein deaktiviert; deine URL bleibt beim Deaktivieren gespeichert.",
            "Kostenloser öffentlicher Senderkatalog von iptv-org, nach Sprache sortiert.",
            "Passt die Größe von Menüs, Schaltflächen und Texten in der App an.",
            "Untertitel an", "Untertitel aus",
            "Schließt das aktuelle Fenster.",
            "Zeigt nur funktionierende Kanäle mit aktivem Signal an. Diese Option garantiert nicht, dass der Stream eines Kanals verfügbar ist.",
            "Prüft Kanäle automatisch im Hintergrund und blendet inaktive aus. Diese Option garantiert nicht, dass der Stream eines Kanals verfügbar ist.",
            "Einstellungen in Allgemein auf Standardwerte zurücksetzen? Das Profil wird dabei nicht gelöscht.",
            "Setzt die Einstellungen in Allgemein zurück. Das Profil wird dabei nicht gelöscht.",
            "Legt fest, ob Sender dieser Kategorie in der Seitenleiste und unter Alle erscheinen.",
            "Verschiebt diese Kategorie nach oben oder unten, um ihre Position in der Seitenleiste festzulegen.",
            "Zeigt alle verfügbaren Kategorien in der Seitenleiste und unter Alle an.",
            "Blendet alle Kategorien auf einmal aus, damit du gezielt nur gewünschte auswählen kannst.",
            "Blendet wieder alle Kategorien ein, stellt die ursprüngliche Reihenfolge her und entfernt angeheftete Favoriten.",
            "Deine aktuelle Auswahl wird ersetzt",
            "Markieren", "Abwählen",
            "Wenn keine eigene URL eingegeben wird, wird standardmäßig dieser Katalog verwendet.",
            "Dieses Video kann nicht abgespielt werden",
            "Du kannst versuchen, es in einem anderen Player zu öffnen oder den Kanal zu wechseln.",
            "Drücke OK, um es zu aktivieren.",
            "Zoom", "Original", "Ausfüllen", "Strecken"
        });
        addOverride("ca", ovKeys, new String[] {
            "Opcions",
            "Aquest canal només envia àudio ara mateix, sense imatge.\n\nNormalment és cosa de la transmissió del proveïdor, no del teu dispositiu ni de la teva connexió. Pots continuar escoltant o provar un altre reproductor.",
            "Aquest canal només envia imatge ara mateix, sense so.\n\nNormalment és cosa de la transmissió del proveïdor, no del teu dispositiu ni de la teva connexió. Pots continuar mirant o provar un altre reproductor.",
            "Obrir en un altre reproductor", "Entesos",
            "Només àudio: el proveïdor no envia imatge en aquest canal ara mateix.",
            "Sense so", "Prem ◀ o ▶ per tancar",
            "Marcar totes", "Desmarcar totes",
            "Se substituirà la selecció actual",
            "Se substituirà la selecció actual",
            "+ Afegir perfil", "Usar URL personalitzada",
            "El mode URL personalitzada és actiu a Avançat. Prem OK aquí per tornar al catàleg.",
            "Carrega la teva pròpia llista M3U des d'una adreça web o de la xarxa local (p. ex. 192.168.1.100:8080/playlist.m3u). Mentre és actiu, el catàleg de General queda desactivat; la URL es recorda si el desactives.",
            "Catàleg públic i gratuït de canals d'iptv-org, agrupat per idioma.",
            "Ajusta la mida dels menús, botons i textos de l'aplicació.",
            "Subtítols activats", "Subtítols desactivats",
            "Tanca la finestra actual.",
            "Mostra únicament els canals que funcionen amb senyal actiu. Aquesta opció no garanteix que la transmissió d'algun canal estigui disponible.",
            "Comprova en segon pla l'estat dels canals i amaga els que no tenen senyal. Aquesta opció no garanteix que la transmissió d'algun canal estigui disponible.",
            "Vols restablir les opcions de General als valors predeterminats? Això no eliminarà el perfil.",
            "Restableix les opcions de General als valors predeterminats. Això no eliminarà el perfil.",
            "Defineix si els canals d'aquesta categoria apareixen al menú lateral i a la vista Tots.",
            "Puja o baixa aquesta categoria per decidir en quina posició apareix a la barra lateral.",
            "Mostra totes les categories disponibles a la barra lateral i a Tots.",
            "Amaga totes les categories de cop per triar després només les que vulguis veure.",
            "Torna a mostrar totes les categories, recupera l'ordre original i treu les seccions fixades amb estrella.",
            "Se substituirà la selecció actual",
            "Marcar", "Desmarcar",
            "Si no hi ha URL personalitzada, s'assigna per defecte el d'aquest catàleg.",
            "No es pot reproduir aquest vídeo",
            "Pots provar d'obrir-lo en un altre reproductor o canviar de canal.",
            "Prem OK per activar-lo.",
            "Zoom", "Original", "Omplir", "Estirar"
        });
    }

    private static void addOverride(String code, String[] keys, String[] vals) {
        Map<String, String> m = new HashMap<>(keys.length * 2);
        for (int i = 0; i < keys.length && i < vals.length; i++) m.put(keys[i], vals[i]);
        OVERRIDE_DICT.put(code, m);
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

    private static void addExtra(String code, String[] keys, String[] vals) {
        Map<String, String> m = new HashMap<>(keys.length * 2);
        for (int i = 0; i < keys.length && i < vals.length; i++) m.put(keys[i], vals[i]);
        EXTRA_DICT.put(code, m);
    }

    static void init(Context c) {
        SharedPreferences prefs = Profiles.getPrefs(c);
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
        Map<String, String> om = OVERRIDE_DICT.get(activeLang);
        if (om == null) om = OVERRIDE_DICT.get("en");
        if (om != null) {
            String v = om.get(key);
            if (v != null) return v;
        }
        Map<String, String> m = DICT.get(activeLang);
        if (m != null) {
            String v = m.get(key);
            if (v != null) return v;
        }
        Map<String, String> em = EXTRA_DICT.get(activeLang);
        if (em != null) {
            String v = em.get(key);
            if (v != null) return v;
        }
        Map<String, String> en = DICT.get("en");
        String fallback = en != null ? en.get(key) : null;
        if (fallback != null) return fallback;
        Map<String, String> een = EXTRA_DICT.get("en");
        fallback = een != null ? een.get(key) : null;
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
