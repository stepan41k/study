% ЛР4, вариант 15: Экспертная система (на правилах), предметная область — Компьютерные вирусы
% Запуск (SWI-Prolog): ?- [lab4_variant15_rules].
%                       ?- start.

:- dynamic xpositive/2.
:- dynamic xnegative/2.

% --- Сброс ответов ---
clear_facts :-
    retractall(xpositive(_, _)),
    retractall(xnegative(_, _)).

% --- Интерфейс вопросов (консоль) ---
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

negative(X, Y) :-
    xnegative(X, Y), !.

% --- Вспомогательные признаки (группы) ---
% type_group
is_group(worm_like) :-
    positive(type_is, worm), !.
is_group(worm_like) :-
    positive(spreads_by, network_wide), !.
is_group(trojan_like) :-
    positive(type_is, trojan), !.
is_group(ransom_like) :-
    positive(type_is, ransomware), !.
is_group(virus_like) :-
    positive(type_is, file_virus), !.

% --- Правила: идентификация вируса/вредоносного ПО (>=12 объектов) ---
virus_is('ILOVEYOU') :-
    positive(type_is, worm),
    positive(spreads_by, email_attachment),
    positive(target_os, windows),
    positive(payload, steals_and_spreads),
    positive(needs_user_action, yes),
    !.

virus_is('Mydoom') :-
    positive(type_is, worm),
    positive(spreads_by, email),
    positive(target_os, windows),
    positive(payload, backdoor_and_spam),
    !.

virus_is('WannaCry') :-
    positive(type_is, ransomware),
    positive(spreads_by, network_wide),
    positive(target_os, windows),
    positive(has_ransom, yes),
    !.

virus_is('NotPetya') :-
    positive(type_is, ransomware),
    positive(spreads_by, network_wide),
    positive(target_os, windows),
    positive(payload, destructive_wipe),
    !.

virus_is('CryptoLocker') :-
    positive(type_is, ransomware),
    positive(spreads_by, email_attachment),
    positive(target_os, windows),
    positive(has_ransom, yes),
    positive(needs_user_action, yes),
    !.

virus_is('Conficker') :-
    positive(type_is, worm),
    positive(spreads_by, network_wide),
    positive(target_os, windows),
    positive(payload, backdoor),
    !.

virus_is('CodeRed') :-
    positive(type_is, worm),
    positive(spreads_by, network_web),
    positive(target_os, windows_server),
    positive(payload, deface_and_ddos),
    !.

virus_is('Melissa') :-
    positive(type_is, macro_virus),
    positive(spreads_by, email_doc),
    positive(target_os, windows_office),
    positive(needs_user_action, yes),
    !.

virus_is('Sasser') :-
    positive(type_is, worm),
    positive(spreads_by, network_wide),
    positive(target_os, windows),
    positive(payload, system_crash),
    !.

virus_is('Sobig') :-
    positive(type_is, worm),
    positive(spreads_by, email),
    positive(target_os, windows),
    positive(payload, spam_relay),
    !.

virus_is('Zeus') :-
    positive(type_is, trojan),
    positive(spreads_by, phishing),
    positive(target_os, windows),
    positive(payload, banking_steal),
    !.

virus_is('Emotet') :-
    positive(type_is, trojan),
    positive(spreads_by, email),
    positive(target_os, windows),
    positive(payload, dropper),
    !.

virus_is('Stuxnet') :-
    positive(type_is, worm),
    positive(spreads_by, usb_and_network),
    positive(target_os, windows_scada),
    positive(payload, sabotage_industrial),
    !.

virus_is('Petya') :-
    positive(type_is, ransomware),
    positive(spreads_by, network_wide),
    positive(target_os, windows),
    positive(has_ransom, yes),
    !.

virus_is('PlugX') :-
    positive(type_is, trojan),
    positive(spreads_by, usb),
    positive(target_os, windows),
    positive(payload, remote_control),
    !.

% --- Запуск консультации ---
start :-
    clear_facts,
    writeln('=== ES (rules-based), variant 15: Computer Viruses ==='),
    writeln('Answer with y. or n. when asked.'),
    ( virus_is(Name) ->
        format('~nResult: likely malware/sample class -> ~w~n', [Name])
    ; writeln('~nResult: could not identify (not enough facts / not in KB).')
    ),
    writeln('--- facts ---'),
    listing(xpositive),
    listing(xnegative).

% Пример ручного запуска после start: повторный ?- start.