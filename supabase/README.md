# Supabase setup

1. Create a Supabase project and run `schema.sql` in the SQL Editor.
2. In the project settings, copy the Project URL and the publishable key (or legacy `anon` key). Never use the `service_role` key in the Android app.
3. Add these entries to the local `local.properties` file at the repository root. Do not commit this file:

   ```properties
   supabase.url=https\://YOUR_PROJECT_ID.supabase.co
   supabase.anon.key=YOUR_PUBLISHABLE_OR_ANON_KEY
   ```

4. In Android Studio, sync Gradle, then run the app from Android Studio.
5. Enable email/password authentication in Supabase Auth. For an easy classroom demo, either confirm email addresses before the first login or disable email confirmation for the project.
6. To verify offline behavior, sign in while online, create or join a Clean Walk, enable Airplane Mode, and confirm the local list still works. Reconnect and verify the pending changes appear in Supabase.

The app must use Supabase Auth so database row-level security can identify the signed-in user. The public key is not a substitute for row-level security; keep the policies in `schema.sql` enabled.
