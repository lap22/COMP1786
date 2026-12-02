import 'package:material_ui/material_ui.dart';

import '../data/firebase_repository.dart';
import '../models/event_record.dart';
import '../state/event_controller.dart';
import 'event_detail_page.dart';

class HomePage extends StatefulWidget {
  const HomePage({super.key, required this.controller});
  final EventController controller;
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  final _search = TextEditingController();
  EventController get controller => widget.controller;

  @override
  void initState() {
    super.initState();
    controller.initialise();
  }

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  Future<void> _chooseDate() async {
    final visible = controller.filteredEvents;
    final initial =
        controller.dateFilter ??
        (visible.isNotEmpty ? visible.first.date : DateTime.now());
    final date = await showDatePicker(
      context: context,
      initialDate: initial,
      firstDate: DateTime(1),
      lastDate: DateTime(9999, 12, 31),
      helpText: 'FILTER BY EVENT DATE',
    );
    if (date != null && mounted) controller.filterDate(date);
  }

  Future<void> _settings() async {
    final input = TextEditingController(text: controller.databaseUrl);
    final form = GlobalKey<FormState>();
    final selected = await showDialog<String>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Firebase connection'),
        content: SizedBox(
          width: 480,
          child: Form(
            key: form,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Text(
                  'Enter the public Realtime Database URL used by the organiser. '
                  'No administrator password is needed.',
                ),
                const SizedBox(height: 18),
                TextFormField(
                  key: const Key('database-url'),
                  controller: input,
                  keyboardType: TextInputType.url,
                  decoration: const InputDecoration(labelText: 'Database URL'),
                  validator: (value) {
                    try {
                      normaliseDatabaseUrl(value ?? '');
                      return null;
                    } on CatalogException catch (error) {
                      return error.message;
                    }
                  },
                ),
                TextButton(
                  onPressed: () => input.text = courseworkDatabaseUrl,
                  child: const Text('Use coursework Firebase'),
                ),
              ],
            ),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () {
              if (form.currentState!.validate()) {
                Navigator.pop(dialogContext, input.text);
              }
            },
            child: const Text('Save and refresh'),
          ),
        ],
      ),
    );
    // The dialog's route may still animate while its TextField is being disposed.
    if (selected != null && mounted) {
      await controller.changeDatabase(selected);
    }
    // Keep disposal after the route's closing animation.
    await Future<void>.delayed(const Duration(milliseconds: 250));
    input.dispose();
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: controller,
    builder: (context, _) {
      if (_search.text != controller.nameFilter) {
        _search.text = controller.nameFilter;
      }
      final results = controller.filteredEvents;
      return Scaffold(
        appBar: AppBar(
          title: const Text('Event Attendee'),
          actions: [
            IconButton(
              key: const Key('refresh'),
              tooltip: 'Refresh events',
              onPressed: controller.loading ? null : controller.refresh,
              icon: const Icon(Icons.refresh),
            ),
            IconButton(
              tooltip: 'Connection settings',
              onPressed: controller.loading || controller.savingFavourite
                  ? null
                  : _settings,
              icon: const Icon(Icons.settings_outlined),
            ),
          ],
        ),
        body: SafeArea(
          child: RefreshIndicator(
            onRefresh: controller.refresh,
            child: ListView(
              key: const Key('event-list'),
              physics: const AlwaysScrollableScrollPhysics(),
              padding: const EdgeInsets.all(20),
              children: [
                Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 1100),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'DISCOVER',
                          style: Theme.of(context).textTheme.labelLarge
                              ?.copyWith(
                                color: Theme.of(context).colorScheme.primary,
                                letterSpacing: 2,
                              ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'Find your next event',
                          style: Theme.of(context).textTheme.headlineLarge,
                        ),
                        const SizedBox(height: 8),
                        const Text(
                          'Explore events, view their sessions and save '
                          'your favourites.',
                        ),
                        const SizedBox(height: 20),
                        _syncStatus(),
                        if (controller.actionError != null)
                          _notice(
                            controller.actionError!,
                            action: TextButton(
                              onPressed: controller.dismissActionError,
                              child: const Text('Dismiss'),
                            ),
                          ),
                        const SizedBox(height: 20),
                        LayoutBuilder(
                          builder: (context, constraints) {
                            final search = TextField(
                              key: const Key('name-filter'),
                              controller: _search,
                              onChanged: controller.filterName,
                              textInputAction: TextInputAction.search,
                              decoration: InputDecoration(
                                labelText: 'Search event name',
                                prefixIcon: const Icon(Icons.search),
                                suffixIcon: controller.nameFilter.isEmpty
                                    ? null
                                    : IconButton(
                                        tooltip: 'Clear name search',
                                        onPressed: () =>
                                            controller.filterName(''),
                                        icon: const Icon(Icons.close),
                                      ),
                              ),
                            );
                            final date = Row(
                              children: [
                                Expanded(
                                  child: OutlinedButton.icon(
                                    key: const Key('date-filter'),
                                    onPressed: _chooseDate,
                                    style: OutlinedButton.styleFrom(
                                      minimumSize: const Size(0, 56),
                                    ),
                                    icon: const Icon(Icons.calendar_month),
                                    label: Text(
                                      controller.dateFilter == null
                                          ? 'Choose event date'
                                          : formatDate(controller.dateFilter!),
                                    ),
                                  ),
                                ),
                                if (controller.dateFilter != null)
                                  IconButton(
                                    tooltip: 'Clear date filter',
                                    onPressed: () =>
                                        controller.filterDate(null),
                                    icon: const Icon(Icons.close),
                                  ),
                              ],
                            );
                            if (constraints.maxWidth >= 700) {
                              return Row(
                                children: [
                                  Expanded(flex: 2, child: search),
                                  const SizedBox(width: 16),
                                  Expanded(child: date),
                                ],
                              );
                            }
                            return Column(
                              children: [
                                search,
                                const SizedBox(height: 12),
                                date,
                              ],
                            );
                          },
                        ),
                        const SizedBox(height: 12),
                        Wrap(
                          spacing: 10,
                          runSpacing: 8,
                          children: [
                            FilterChip(
                              key: const Key('favourites-filter'),
                              selected: controller.favouritesOnly,
                              onSelected: controller.filterFavourites,
                              avatar: const Icon(Icons.favorite_border),
                              label: const Text('Favourites only'),
                            ),
                            TextButton(
                              onPressed: controller.clearFilters,
                              child: const Text('Clear filters'),
                            ),
                          ],
                        ),
                        const SizedBox(height: 16),
                        Text(
                          '${results.length} matching event(s)',
                          key: const Key('result-count'),
                        ),
                        const SizedBox(height: 12),
                        if (controller.loading)
                          const Padding(
                            padding: EdgeInsets.all(16),
                            child: LinearProgressIndicator(),
                          ),
                        if (!controller.loading && results.isEmpty)
                          _emptyState(),
                        LayoutBuilder(
                          builder: (context, constraints) {
                            final columns = constraints.maxWidth >= 1000
                                ? 3
                                : constraints.maxWidth >= 650
                                ? 2
                                : 1;
                            final width =
                                (constraints.maxWidth - 16 * (columns - 1)) /
                                columns;
                            return Wrap(
                              spacing: 16,
                              runSpacing: 16,
                              children: [
                                for (final event in results)
                                  SizedBox(
                                    width: width,
                                    child: _eventCard(event),
                                  ),
                              ],
                            );
                          },
                        ),
                        const SizedBox(height: 28),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      );
    },
  );

  Widget _syncStatus() {
    if (controller.loadError != null) {
      return _notice(
        '${controller.loadError}'
        '${controller.events.isNotEmpty ? ' Previously loaded events may be outdated.' : ''}',
        action: TextButton(
          onPressed: controller.loading ? null : controller.refresh,
          child: const Text('Retry'),
        ),
      );
    }
    final updated = controller.lastUpdated;
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(
          Icons.cloud_done_outlined,
          color: Theme.of(context).colorScheme.primary,
        ),
        const SizedBox(width: 10),
        Expanded(
          child: Text(
            controller.loading
                ? 'Loading events from Firebase…'
                : updated == null
                ? 'Refresh to load the event catalog.'
                : 'Loaded ${controller.events.length} event(s) from Firebase '
                      'at ${updated.hour.toString().padLeft(2, '0')}:'
                      '${updated.minute.toString().padLeft(2, '0')}',
          ),
        ),
      ],
    );
  }

  Widget _notice(String text, {required Widget action}) => Card(
    color: const Color(0xfffff0d0),
    child: Padding(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [Text(text), action],
      ),
    ),
  );

  Widget _emptyState() => Padding(
    padding: const EdgeInsets.symmetric(vertical: 30),
    child: Column(
      children: [
        const Icon(Icons.event_note_outlined, size: 42),
        const SizedBox(height: 12),
        Text(
          controller.events.isEmpty && controller.loadError == null
              ? 'No events published yet'
              : 'No matching events',
          style: Theme.of(context).textTheme.titleLarge,
        ),
        const SizedBox(height: 8),
        Text(
          controller.events.isEmpty
              ? 'Refresh after the organiser uploads an event.'
              : 'Change the name, date or favourite filter.',
        ),
      ],
    ),
  );

  Widget _eventCard(EventRecord event) => Card(
    key: ValueKey('event-${event.cloudId}'),
    margin: EdgeInsets.zero,
    child: Padding(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            '${event.type} · ${event.status}',
            style: TextStyle(color: Theme.of(context).colorScheme.primary),
          ),
          const SizedBox(height: 10),
          Text(event.name, style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 14),
          Text(event.displayDate),
          const SizedBox(height: 8),
          Text(event.location),
          const SizedBox(height: 8),
          Text('By ${event.organiser}'),
          const SizedBox(height: 8),
          Text('${event.sessions.length} sessions'),
          const SizedBox(height: 16),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            crossAxisAlignment: WrapCrossAlignment.center,
            children: [
              FilledButton(
                key: ValueKey('view-${event.cloudId}'),
                onPressed: () => Navigator.of(context).push(
                  MaterialPageRoute<void>(
                    builder: (_) =>
                        EventDetailPage(event: event, controller: controller),
                  ),
                ),
                child: const Text('View event'),
              ),
              IconButton.filledTonal(
                key: ValueKey('favourite-${event.cloudId}'),
                tooltip: controller.isFavourite(event.cloudId)
                    ? 'Remove favourite'
                    : 'Save favourite',
                isSelected: controller.isFavourite(event.cloudId),
                selectedIcon: const Icon(Icons.favorite),
                icon: const Icon(Icons.favorite_border),
                onPressed: controller.savingFavourite
                    ? null
                    : () => controller.toggleFavourite(event.cloudId),
              ),
            ],
          ),
        ],
      ),
    ),
  );
}
