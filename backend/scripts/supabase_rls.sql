-- RHIVII Supabase PostgreSQL Row Level Security (RLS) Policies
-- Apply this in Supabase SQL Editor after running Alembic migrations.
-- Ensures direct database / PostgREST access can NEVER read or write another user's private rows.

ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
CREATE POLICY "profiles_owner_all" ON profiles
    FOR ALL USING (auth.uid()::text = id) WITH CHECK (auth.uid()::text = id);

DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'user_preferences', 'user_devices', 'calendar_preferences',
        'companion_favourites', 'conversations', 'messages',
        'voice_sessions', 'voice_transcripts',
        'habits', 'habit_logs', 'goals',
        'tasks', 'projects', 'reminders',
        'notes', 'note_attachments',
        'meals', 'medicine_items', 'medicine_schedules', 'medicine_logs',
        'mood_entries', 'journal_entries', 'breathing_sessions',
        'devotional_routines', 'devotional_logs',
        'memories', 'notifications', 'notification_preferences', 'storage_assets'
    ]
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY;', tbl);
        EXECUTE format(
            'CREATE POLICY %I ON %I FOR ALL USING (auth.uid()::text = user_id) WITH CHECK (auth.uid()::text = user_id);',
            tbl || '_owner_all',
            tbl
        );
    END LOOP;
END $$;

-- Public system companions (read-only) + user-owned custom companions
ALTER TABLE companions ENABLE ROW LEVEL SECURITY;
CREATE POLICY "companions_read" ON companions
    FOR SELECT USING (is_system = true OR auth.uid()::text = owner_user_id);
CREATE POLICY "companions_owner_write" ON companions
    FOR ALL USING (auth.uid()::text = owner_user_id) WITH CHECK (auth.uid()::text = owner_user_id);

-- Public food catalog (read-only) + user-owned custom food items
ALTER TABLE food_items ENABLE ROW LEVEL SECURITY;
CREATE POLICY "food_items_read" ON food_items
    FOR SELECT USING (owner_user_id IS NULL OR auth.uid()::text = owner_user_id);
CREATE POLICY "food_items_owner_write" ON food_items
    FOR ALL USING (auth.uid()::text = owner_user_id) WITH CHECK (auth.uid()::text = owner_user_id);
