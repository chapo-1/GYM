INSERT INTO training_types (training_type_name)
VALUES
    ('fitness'),
    ('yoga'),
    ('Zumba'),
    ('stretching'),
    ('resistance')
    ON CONFLICT (training_type_name) DO NOTHING;