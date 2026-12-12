
# RNR Fun Items

Версии: Minecraft 1.21.1, NeoForge 21.1.252, Java 21, Curios 9.5.1+.

```text
/rnr keepinventory enable <player>
/rnr keepinventory disable <player>
/rnr keepinventory check <player>
/rnr keepinventory list
```

```text
/rnr goggles hide
/rnr goggles show
/rnr goggles status
```

В Minecraft 1.21.1 используется компонент `rnr_fun_items:equipment_effects`:

```mcfunction
/give @p minecraft:leather_helmet[rnr_fun_items:equipment_effects=[{slot:"head",type:"potion",id:"minecraft:night_vision"}]]
/give @p minecraft:stick[rnr_fun_items:equipment_effects=[{slot:"mainhand",type:"flight_speed",multiplier:3.0f}]]
/give @p minecraft:stick[rnr_fun_items:equipment_effects=[{slot:"mainhand",type:"attribute",id:"minecraft:player.block_interaction_range",amount:8.0d}]]
```

- Слоты: `mainhand`, `offhand`, `head`, `chest`, `legs`, `feet`. Эффект действует только в указанном слоте, не в обычном инвентаре или Curios.
- `potion`: ID зарегистрированного эффекта, включая модовые; `level` от 1 до 10. Мгновенное лечение/урон не запускаются пассивным циклом. Неизвестные ID игнорируются. Обычные зелья имеют приоритет; снятие предмета не стирает их оставшееся время. Эффекты самого предмета прекращаются при снятии и не сохраняются как бесконечные зелья в данных игрока.
- `flight_speed`: множитель от 1 до 4, только для обычного свободного полёта при уже имеющемся праве летать. Не разрешает полёт в выживании, не ускоряет ходьбу, элитры или транспорт. Предел добавляемого ускорения — скорость `0.2` (стандартная — `0.05`). Более высокая исходная скорость администратора не уменьшается. После снятия восстанавливается исходная скорость.
- `attribute`: зарегистрированный атрибут игрока, `amount` от -64 до 64; `operation` — `add_value` (по умолчанию), `add_multiplied_base` либо `add_multiplied_total`. Для множителей `amount` ограничен от -0.9 до 3. Модификаторы временные и снимаются вместе с предметом.
- До 8 записей на предмет. Можно объединить несколько свойств в одном списке. Повторяющиеся эффекты не суммируются: берётся максимальный уровень/множитель; для одинакового атрибута и операции — значение с наибольшим модулем.



