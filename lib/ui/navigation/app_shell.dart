import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/constants/app_tabs.dart';
import '../../core/permissions/permission_service.dart';
import '../../core/theme/app_theme.dart';
import '../../data/building_providers.dart';
import '../../positioning/positioning_providers.dart';
import '../../scan/scan_providers.dart';
import '../../sensors/sensor_providers.dart';
import '../screens/assistant_screen.dart';
import '../screens/debug_screen.dart';
import '../screens/finder_screen.dart';
import '../screens/map_screen.dart';
import '../screens/scan_screen.dart';

/// Holds the active bottom navigation tab index.
class SelectedTabNotifier extends Notifier<AppTab> {
  @override
  AppTab build() => AppTab.map;

  void select(AppTab tab) {
    state = tab;
  }
}

final selectedTabProvider = NotifierProvider<SelectedTabNotifier, AppTab>(
  SelectedTabNotifier.new,
);

/// Root 5-tab navigation shell using Riverpod and pill-shaped glassmorphic nav.
class AppShell extends ConsumerStatefulWidget {
  const AppShell({super.key});

  @override
  ConsumerState<AppShell> createState() => _AppShellState();
}

class _AppShellState extends ConsumerState<AppShell>
    with WidgetsBindingObserver {
  static const List<Widget> _screens = [
    MapScreen(),
    FinderScreen(),
    ScanScreen(),
    AssistantScreen(),
    DebugScreen(),
  ];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      ref.read(permissionsProvider.notifier).requestAll();
    });
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    final resumed = state == AppLifecycleState.resumed;
    ref.read(isAppResumedProvider.notifier).setResumed(resumed);
    if (resumed) {
      ref.read(permissionsProvider.notifier).refresh();
    }
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final selectedTab = ref.watch(selectedTabProvider);
    // Warm up building.json loading at shell root.
    ref.watch(buildingDataProvider);
    // Feed shared sensor streams into positioning only when Finder/Debug is active & resumed.
    ref.watch(positioningSensorBridgeProvider);
    // Watch accelerometer posture switching between Finder and Finder-opened Scan.
    ref.watch(orientationNavigationBridgeProvider);

    return Scaffold(
      extendBody: true,
      body: DecoratedBox(
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [
              AppTheme.backgroundTop,
              AppTheme.backgroundBottom,
            ],
          ),
        ),
        child: IndexedStack(
          index: selectedTab.index,
          children: _screens,
        ),
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.fromLTRB(12, 0, 12, 12),
        child: GlassPill(
          padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 6),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceAround,
            children: [
              for (final tab in AppTab.values)
                Expanded(
                  child: _PillNavItem(
                    tab: tab,
                    selected: tab == selectedTab,
                    onTap: () {
                      if (tab == AppTab.scan) {
                        ref
                            .read(scanLaunchSourceProvider.notifier)
                            .setSource(ScanLaunchSource.manualTab);
                      }
                      ref.read(selectedTabProvider.notifier).select(tab);
                    },
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

class _PillNavItem extends StatelessWidget {
  const _PillNavItem({
    required this.tab,
    required this.selected,
    required this.onTap,
  });

  final AppTab tab;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colorScheme = Theme.of(context).colorScheme;
    final foreground =
        selected ? colorScheme.primary : colorScheme.onSurfaceVariant;

    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(999),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          padding: const EdgeInsets.symmetric(vertical: 8, horizontal: 4),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(999),
            color: selected
                ? colorScheme.primary.withValues(alpha: 0.14)
                : Colors.transparent,
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(
                selected ? tab.activeIcon : tab.icon,
                size: 22,
                color: foreground,
              ),
              const SizedBox(height: 2),
              Text(
                tab.label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: Theme.of(context).textTheme.labelSmall?.copyWith(
                      color: foreground,
                      fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                    ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
