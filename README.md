# Fast 2.0

Клиентский мод под Minecraft 1.21.11 / Fabric / Java 21.

## Сборка

```sh
./gradlew build
```

JAR находится в `build/libs/`. GitHub Actions также собирает проект при push.

## Управление

- Right Alt — меню Fast. В Visuals стрелки переключают World, Effects и HUD.
- В HUD можно независимо включить информационную панель (FPS, ping, XYZ) и карточку здоровья существа под прицелом.
- C — удерживаемый Zoom (если включён); колёсико регулирует приближение.
- Page Down три раза в меню — дополнительные настройки.
- Для бинда нажмите кнопку и нужную клавишу; Escape, Delete или Backspace очищает ожидающий бинд.
- `.help` — локальные команды Fast.

Большинство модулей, биндов и оформление сбрасываются при смене игрового сеанса.
Между сеансами сохраняются только шесть полей FastPlace / FastBreak, как и в предыдущих версиях.

Используйте модули только там, где это допускают правила сервера. Ldac требует установленного Distant Horizons.

## Combat (второе меню)

Right Alt → три нажатия Page Down: откроется страница Combat. Стрелками можно
перейти между Trigger, Defense, Mace / Friends и Binds, а также прежними страницами.

- **TriggerBot** — атака только видимой сущности под прицелом с обычной перезарядкой; фильтры игроков/враждебных мобов, оружие, критический удар, задержка.
- **AutoTotem** — обычная перестановка тотема в левую руку по порогу HP (1 HP = половина сердца), опция поиска только в хотбаре. Автоматического обратного переключения нет.
- **AutoPotion** — лечебное взрывное зелье из хотбара, когда игрок смотрит вниз на земле; порог HP, опционально после недавней атаки.
- **AutoMace** — атака при падении с булавой в руке и целью под прицелом, настраиваемая высота падения.
- **NoFriendDamage** — защита друзей для обычных атак, KillAura, AimAssist и TriggerBot/AutoMace. Локальные команды `.friend add <name>`, `.friend remove <name>`, `.friend list`, `.friend clear`.

Функции включаются независимо, по умолчанию выключены и сбрасываются между игровыми сеансами.
Второе меню сохраняет предыдущие модули. Реализации самостоятельные; специальных режимов Nuclear для отдельных серверов, его ресурсов и байткода здесь нет.

### Combat browser

Right Alt → 3× Page Down opens the Combat module browser. Left click toggles;
right click (or the arrow button) opens module settings. Scroll or page buttons
navigate the module list and settings independently. Back returns to the
previous secondary menu. All new options and binds are session-only.

The additional independent implementations are deliberately vanilla-oriented:
- AutoSwap / ArrowSwap: one-shot normal offhand inventory swap.
- AuraSwap: one-shot selection of a Fast attack module.
- AntiBot: optional conservative tab-list filter; it can exclude custom NPCs and does not remove entities.
- CrystalAura / AntiCrystal / AutoExplosion / CrystalOptimizer: crosshair crystal interactions, health/range/distance and shared delay; the last two require the use key. No hidden rotations, server-specific modes or damage calculator.
- AnchorAura: ordinary crosshair anchor interaction in the Overworld/End; health/distance guard and nearby target.
- WebTrap: cobweb placement on the aimed block near a visible enemy.
- TargetPearl: one-shot normal pearl throw toward a recent target when already aimed at it.
- TargetStrafe: orient toward a visible target while manually strafing, with optional jump.
- ElytraTarget / ProjectileHelper: smoothly aim toward a visible recent target, with approximate movement lead.
- CriticalAssist: natural jump helper, **not** Nuclear's PacketCriticals packet behavior.
- InterruptHealing: ordinary attacks on a visible entity using a healing item.

Nuclear's AimDayz, SyncTps, and Xbox remain unimplemented pending a description
of their actual functions. Exact Nuclear server-specific modes and parameter
defaults are not replicated. The explosion guards are approximate, not damage
simulation or a guarantee against self-damage.

### Second-menu Combat and Render

The Combat browser (PageDown three times; right-click a module or use its arrow) has independent target filters, aim prediction, stop-on-target, smart criticals, shield release, TargetStrafe options, conservative crystal cover, and three aura-switch modes. SyncTps estimates tick rate from world-time packets and can extend normal attack cooldown. AntiBot uses tab-list heuristics rather than server-specific profiles; hiding is client-side. HitBox affects local targeting only; Velocity and ElytraLock affect client velocity updates, not server authority. ItemRelease supports charged bow/trident release.

The Render: Saturation page in the second menu provides 0–300% intensity in 10% increments (100% is unmodified), a toggle and reset. The original Visuals presets remain available, including the legacy high-gain preset. Both controls share the same rendering state; settings remain session-only. The effect uses Fast's own GLSL shader and never loads native injector code.
