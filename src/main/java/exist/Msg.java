package exist;

enum Msg {
    BAD_CONFIG("Не удалось загрузить config.yml. Проверь консоль.","Не вдалося завантажити config.yml. Перевір консоль.","Cannot load config.yml. Check the console."),
    TITLE("ТЕБЯ НЕ СУЩЕСТВУЕТ", "ТЕБЕ НЕ ІСНУЄ", "YOU DON'T EXIST"),
    PROVE("Докажи обратное.", "Доведи протилежне.", "Prove otherwise."),
    BACK("Ты снова в обычном мире.", "Ти знову у звичайному світі.", "You're visible again."),
    LATIN("Латиница запрещена.", "Латиницю заборонено.", "Don't reveal your own username."),
    PRIVATE("[Лично] ", "[Приватно] ", "[Private] "),
    ONLINE("В сети (", "У мережі (", "Online ("),
    ALLOWED("Доступны /exist timer и /gmsg <текст>.", "Доступні /exist timer і /gmsg <текст>.", "Available commands are /exist timer and /gmsg <message>."),
    MSG("Для исчезнувших — /gmsg <текст>", "Для зниклих — /gmsg <текст>", "Hidden players can use /gmsg <message>"),
    AIM("Наведи прицел на исчезнувшего в пределах 16 блоков.", "Наведи приціл на зниклого гравця в межах 16 блоків.", "Aim at a hidden player within 16 blocks."),
    GUESS("Для обычных игроков — /guess <ник>", "Для звичайних гравців — /guess <нік>", "Visible players can use /guess <name>"),
    RIGHT("Ты угадал. Игрок вернулся.", "Ти вгадав. Гравець повернувся.", "Correct! The player is back."),
    WRONG("Не угадал. Следующая попытка через ", "Не вгадав. Наступна спроба через ", "Wrong guess. Try again in "),
    ATTEMPT("Попытка — ", "Спроба — ", "Next guess — "),
    DENIED("Нет прав.", "Бракує прав.", "You don't have permission."),
    RELOAD("Настройки обновлены.", "Налаштування оновлено.", "Settings reloaded."),
    COUNT("Исчезнувших всего — ", "Усього зниклих — ", "Total hidden — "),
    ACTIVE(". В сети — ", ". У мережі — ", ". Online — "),
    OFFLINE("Игрок не в сети.", "Гравець не в мережі.", "Player is offline."),
    SAME("Уже в этом состоянии.", "Гравець уже в цьому стані.", "Player is already in that state."),
    DONE("Готово.", "Готово.", "Done."),
    ONE("Можно поставить только один блок.", "Можна поставити лише один блок.", "You can place only one block at a time."),
    WRITE("На текст — ", "На текст — ", "Time to write — "),
    SECONDS(" сек. Без латиницы.", " с. Без латиниці.", " s. Don't write your own username."),
    EXPIRED("Время истекло или это старая табличка.", "Час минув або це стара табличка.", "Time ran out or this sign is old."),
    REJECTED("Латиница запрещена. Текст отклонён.", "Латиницю заборонено. Текст відхилено.", "Text rejected. Don't reveal your own username."),
    ERROR("Ошибка state.yml", "Помилка state.yml", "Failed to read state.yml"),
    READY("готово", "готово", "ready"),
    BREAK("ᴧоʍᴀᴛь", "ламати", "ʙʀᴇᴀᴋ"),
    PLACE("ᴄᴛᴀʙиᴛь", "ставити", "ᴘʟᴀᴄᴇ"),
    SIGN("ᴛᴀбᴧичᴋᴀ", "табличка", "ꜱɪɢɴ"),
    SHORT("пиᴄᴀᴛь", "писати", "ᴡʀɪᴛᴇ"),
    LONG("пиᴄᴀᴛь нᴀ ᴛᴀбᴧичᴋᴇ", "писати на табличці", "ᴡʀɪᴛᴇ ᴏɴ ᴀ ꜱɪɢɴ"),
    CAN("ʙы ʍожᴇᴛᴇ ", "ви можете ", "ʏᴏᴜ ᴄᴀɴ "),
    WAIT("оᴄᴛᴀᴧоᴄь ", "залишилося ", "ᴡᴀɪᴛ "),
    HELP("/exist start|stop <ник> · status · reload · timer", "/exist start|stop <нік> · status · reload · timer", "/exist start|stop <name> · status · reload · timer");
    private final String[] values;
    private static volatile int lang;
    Msg(String ru,String uk,String en){ values=new String[]{ru,uk,en}; }
    String get(){return values[lang];}
    static boolean addDefault(org.bukkit.configuration.file.YamlConfiguration disk){
        if(disk.isSet("language"))return false;
        disk.set("language","ru");
        disk.setComments("language",java.util.List.of("ru / uk / en — /exist reload"));
        return true;
    }
    static boolean english(){return lang==2;}
    static boolean select(String code){
        switch(code.trim().toLowerCase(java.util.Locale.ROOT)){
            case "ru" -> lang=0;
            case "uk","ua" -> lang=1;
            case "en" -> lang=2;
            default -> {lang=0;return false;}
        }
        return true;
    }
}
