% ЛР5, вариант 15: интерфейс на естественном (русском) языке (ключевые слова) поверх ЭС (rules-based)
% Запуск (SWI-Prolog): ?- [lab5_variant15_nl_rules].
%                       ?- nl_loop.

:- dynamic xpositive/2.
:- dynamic xnegative/2.

% --- Факты-объекты (последние слова-запросы), должны совпадать с именами в virus_is ---
known_object('iloveyou').
known_object('mydoom').
known_object('wannacry').
known_object('notpetya').
known_object('cryptolocker').
known_object('conficker').
known_object('codered').
known_object('melissa').
known_object('sasser').
known_object('sobig').
known_object('zeus').
known_object('emotet').
known_object('stuxnet').
known_object('petya').
known_object('plugx').

% --- Разбор строки в список слов (упрощённо для кириллицы/латиницы) ---
split_ws([], []).
split_ws([C|Cs], Out) :-
    char_type(C, space), !,
    split_ws(Cs, Out).
split_ws(Str, [W|Ws]) :-
    take_word(Str, WChars, Rest),
    WChars \= [],
    string_chars(W, WChars),
    split_ws(Rest, Ws).
split_ws([_|Cs], Ws) :- split_ws(Cs, Ws).

take_word([], [], []).
take_word([C|Cs], [], [C|Cs]) :-
    char_type(C, space), !.
take_word([C|Cs], [C|Wc], Rest) :-
    take_word(Cs, Wc, Rest).

normalize_word(WIn, WOut) :-
    string_lower(WIn, W1),
    % убрать простую пунктуацию в конце
    string_chars(W1, L),
    strip_punct(L, L2),
    string_chars(WOut, L2).

strip_punct([], []).
strip_punct([C], Res) :-
    ( C == '.' ; C == ',' ; C == '!' ; C == '?' ; C == ';' ; C == ':' ), !, Res = [].
strip_punct([C|Cs], [C|Rs]) :- strip_punct(Cs, Rs).

parse_line(LineStr, WordsNorm) :-
    string_chars(LineStr, Chars),
    split_ws(Chars, Ws),
    maplist(normalize_word, Ws, WordsNorm).

% --- Ключевые слова: первое слово — действие, последнее — объект ---
is_find_kw(W) :-
    ( W == 'найти' ; W == 'найди' ; W == 'проверить' ; W == 'проверка'
    ; W == 'определи' ; W == 'что' ; W == 'какой' ; W == 'какая' ; W == 'подскажи' ).

extract_keys(Words, Action, Obj) :-
    Words \= [],
    last(Words, LastRaw),
    normalize_word(LastRaw, Obj),
    nth0(0, Words, FirstRaw),
    normalize_word(FirstRaw, Action).

% --- Подключаем логику правил (повторяем минимально): факты вопросов ---
clear_facts :-
    retractall(xpositive(_, _)),
    retractall(xnegative(_, _)).

ask(X, Y) :-
    format('~w ~w? (y/n): ', [X, Y]),
    read(Ans),
    ( Ans == y -> assertz(xpositive(X, Y))
    ; Ans == yes -> assertz(xpositive(X, Y))
    ; assertz(xnegative(X, Y)), fail
    ).

positive(X, Y) :-
    xpositive(X, Y), !.
positive(X, Y) :-
    \+ xnegative(X, Y),
    ask(X, Y).

virus_is('ILOVEYOU') :-
    positive(type_is, worm), positive(spreads_by, email_attachment),
    positive(target_os, windows), positive(payload, steals_and_spreads), positive(needs_user_action, yes), !.
virus_is('Mydoom') :-
    positive(type_is, worm), positive(spreads_by, email), positive(target_os, windows), positive(payload, backdoor_and_spam), !.
virus_is('WannaCry') :-
    positive(type_is, ransomware), positive(spreads_by, network_wide), positive(target_os, windows), positive(has_ransom, yes), !.
virus_is('NotPetya') :-
    positive(type_is, ransomware), positive(spreads_by, network_wide), positive(target_os, windows), positive(payload, destructive_wipe), !.
virus_is('CryptoLocker') :-
    positive(type_is, ransomware), positive(spreads_by, email_attachment), positive(target_os, windows), positive(has_ransom, yes), positive(needs_user_action, yes), !.
virus_is('Conficker') :-
    positive(type_is, worm), positive(spreads_by, network_wide), positive(target_os, windows), positive(payload, backdoor), !.
virus_is('CodeRed') :-
    positive(type_is, worm), positive(spreads_by, network_web), positive(target_os, windows_server), positive(payload, deface_and_ddos), !.
virus_is('Melissa') :-
    positive(type_is, macro_virus), positive(spreads_by, email_doc), positive(target_os, windows_office), positive(needs_user_action, yes), !.
virus_is('Sasser') :-
    positive(type_is, worm), positive(spreads_by, network_wide), positive(target_os, windows), positive(payload, system_crash), !.
virus_is('Sobig') :-
    positive(type_is, worm), positive(spreads_by, email), positive(target_os, windows), positive(payload, spam_relay), !.
virus_is('Zeus') :-
    positive(type_is, trojan), positive(spreads_by, phishing), positive(target_os, windows), positive(payload, banking_steal), !.
virus_is('Emotet') :-
    positive(type_is, trojan), positive(spreads_by, email), positive(target_os, windows), positive(payload, dropper), !.
virus_is('Stuxnet') :-
    positive(type_is, worm), positive(spreads_by, usb_and_network), positive(target_os, windows_scada), positive(payload, sabotage_industrial), !.
virus_is('Petya') :-
    positive(type_is, ransomware), positive(spreads_by, network_wide), positive(target_os, windows), positive(has_ransom, yes), !.
virus_is('PlugX') :-
    positive(type_is, trojan), positive(spreads_by, usb), positive(target_os, windows), positive(payload, remote_control), !.

run_consultation :-
    clear_facts,
    writeln('Запуск консультации (rules-based)...'),
    ( virus_is(Name) ->
        format('Результат: ~w~n', [Name])
    ; writeln('Результат: не удалось идентифицировать по введённым признакам.')
    ).

% --- Обработка фразы пользователя ---
handle_input(Line) :-
    ( Line == 'выход' ; Line == 'exit' ; Line == 'quit' ), !,
    writeln('Выход.'),
    halt.

handle_input(Line) :-
    parse_line(Line, Words),
    ( Words == [] ->
        writeln('Пустой ввод.')
    ; extract_keys(Words, Action, Obj),
      ( \+ is_find_kw(Action) ->
          writeln('Не понял команду (ожидается: найти/проверить/определи ...).')
      ; ( known_object(Obj) ->
            format('Ключевые слова: команда="~w", объект="~w"~n', [Action, Obj]),
            run_consultation
        ; format('Объект "~w" не найден в базе (пример: iloveyou, wannacry, zeus...).~n', [Obj])
        )
      )
    ).

nl_loop :-
    writeln('=== NL-интерфейс (вариант 15, rules), введите фразу на русском или exit ==='),
    repeat,
    write('> '),
    read_line_to_string(user_input, S),
    ( S == end_of_file -> true
    ; handle_input(S),
      S == 'выход'
    ),
    !.