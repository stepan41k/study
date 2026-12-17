% ЛР4, вариант 15: Экспертная система (на логике/фактах + правила вывода), Компьютерные вирусы
% Запуск (SWI-Prolog): ?- [lab4_variant15_logic].
%                       ?- run.

:- dynamic yes/1.
:- dynamic no/1.

clear_all :-
    retractall(yes(_)),
    retractall(no(_)).

% --- Атрибуты/условия (>=8). Каждый cond(Id, Text) ---
cond(1, 'type_is = worm').
cond(2, 'type_is = trojan').
cond(3, 'type_is = ransomware').
cond(4, 'type_is = macro_virus').
cond(5, 'spreads_by = email / email_attachment').
cond(6, 'spreads_by = network_wide').
cond(7, 'spreads_by = usb').
cond(8, 'target_os = windows').
cond(9, 'has_ransom = yes').
cond(10, 'payload includes backdoor/dropper/steal').
cond(11, 'needs_user_action = yes').
cond(12, 'spreads_by = phishing').

% --- Объекты (>=12): rule(Id, Group, Name, [CondIds]) ---
rule(1, malware, 'ILOVEYOU', [1,5,8,11]).
rule(2, malware, 'Mydoom', [1,8,10]).
rule(3, malware, 'WannaCry', [3,6,8,9]).
rule(4, malware, 'NotPetya', [3,6,8]).
rule(5, malware, 'CryptoLocker', [3,5,8,9,11]).
rule(6, malware, 'Conficker', [1,6,8,10]).
rule(7, malware, 'CodeRed', [1,6]).
rule(8, malware, 'Melissa', [4,5,11]).
rule(9, malware, 'Sasser', [1,6,8]).
rule(10, malware, 'Sobig', [1,5,8,10]).
rule(11, malware, 'Zeus', [2,8,10,12]).
rule(12, malware, 'Emotet', [2,5,8,10]).
rule(13, malware, 'Stuxnet', [1,7,8]).
rule(14, malware, 'Petya', [3,6,8,9]).
rule(15, malware, 'PlugX', [2,7,8,10]).

% --- Механизм вывода (логический стиль) ---
go(_, Goal) :-
    \+ rule(_, _, Goal, _), !,
    format('Result (logic-based): ~w~n', [Goal]).

go(History, Goal) :-
    rule(RuleId, _, Goal, Conds),
    \+ member(RuleId, History),
    check(RuleId, History, Conds),
    % нашли совпадение по условиям -> выводим Goal как результат
    format('Matched rule ~w for: ~w~n', [RuleId, Goal]),
    true.

check(_, _, []) :- !.
check(RuleId, History, [C|Rest]) :-
    ( yes(C) -> true
    ; no(C) -> !, fail
    ; ask_cond(C),
      ( yes(C) -> true ; !, fail )
    ),
    check(RuleId, History, Rest).

ask_cond(Cid) :-
    cond(Cid, Text),
    format('~w? (y/n): ', [Text]),
    read(Ans),
    ( Ans == y -> assertz(yes(Cid))
    ; Ans == yes -> assertz(yes(Cid))
    ; assertz(no(Cid))
    ).

% Поиск: перебираем все объекты и выводим те, условия которых удовлетворены
find_all :-
    writeln('--- Checking known malware entries ---'),
    forall(rule(Rid, _, Name, Conds),
           ( catch((check(Rid, [], Conds), format('LIKELY: ~w (rule ~w)~n', [Name, Rid])), _, fail)
           ; true
           )),
    writeln('--- done ---').

run :-
    clear_all,
    writeln('=== ES (logic-based), variant 15: Computer Viruses ==='),
    writeln('Answer y. or n.'),
    find_all,
    writeln('Facts yes:'),
    listing(yes),
    writeln('Facts no:'),
    listing(no).