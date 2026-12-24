## What and why

## Database changes
None / describe the change and the `ALTER` statements to run.

## Checklist
- [ ] **Clean and Build** succeeds
- [ ] Tests pass (**Test Project**)
- [ ] Layers respected: ui -> service -> dao (no SQL in ui or service)
- [ ] All SQL uses `PreparedStatement`; resources use try-with-resources
- [ ] Protected actions call `AuthService.require(...)`
- [ ] `schema.sql` updated if the database changed
- [ ] No passwords, server addresses or `db.properties` committed