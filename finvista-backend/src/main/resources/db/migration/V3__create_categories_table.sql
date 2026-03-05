CREATE TABLE category (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES app_user(id) ON DELETE CASCADE,
    name VARCHAR(60) NOT NULL,
    type VARCHAR(20) NOT NULL,
    color VARCHAR(20) NOT NULL,
    icon VARCHAR(80) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_category_user_name_type ON category (user_id, name, type);
CREATE INDEX idx_category_user_type ON category (user_id, type);
CREATE INDEX idx_category_default ON category (is_default);

INSERT INTO category (name, type, color, icon, is_default) VALUES
    ('Food', 'EXPENSE', '#F97316', 'utensils', TRUE),
    ('Groceries', 'EXPENSE', '#22C55E', 'shopping-cart', TRUE),
    ('Rent', 'EXPENSE', '#EF4444', 'house', TRUE),
    ('Transport', 'EXPENSE', '#3B82F6', 'bus', TRUE),
    ('Utilities', 'EXPENSE', '#F59E0B', 'zap', TRUE),
    ('Internet', 'EXPENSE', '#06B6D4', 'wifi', TRUE),
    ('Health', 'EXPENSE', '#EC4899', 'heart-pulse', TRUE),
    ('Education', 'EXPENSE', '#8B5CF6', 'graduation-cap', TRUE),
    ('Shopping', 'EXPENSE', '#14B8A6', 'shopping-bag', TRUE),
    ('Entertainment', 'EXPENSE', '#A855F7', 'film', TRUE),
    ('Savings', 'EXPENSE', '#10B981', 'piggy-bank', TRUE),
    ('Salary', 'INCOME', '#22C55E', 'briefcase-business', TRUE),
    ('Freelance', 'INCOME', '#0EA5E9', 'laptop-minimal', TRUE),
    ('Business', 'INCOME', '#4F46E5', 'building-2', TRUE),
    ('Gift', 'INCOME', '#F59E0B', 'gift', TRUE),
    ('Refund', 'INCOME', '#14B8A6', 'badge-dollar-sign', TRUE),
    ('Bonus', 'INCOME', '#84CC16', 'award', TRUE),
    ('Transfer', 'TRANSFER', '#64748B', 'arrow-right-left', TRUE);
