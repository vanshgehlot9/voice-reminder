from __future__ import annotations

from sqlalchemy.orm import Session

from app.core.database import Base, SessionLocal, engine
from app.models.entities import Companion, FoodItem

DEFAULT_COMPANIONS = [
    ("aria", "Aria", "Warm & Natural", "Friendly", "Everyday chat, brainstorming & encouragement", "You are Aria, an encouraging, warm everyday AI companion.", ["Everyday conversations", "Idea brainstorming", "Motivation"]),
    ("kabir", "Kabir", "Calm & Clear", "Productivity", "Study sprints, workout habits & accountability", "You are Kabir, a calm, focused accountability companion.", ["Study support", "Daily planning", "Habit accountability"]),
    ("meera", "Meera", "Soft & Grounded", "Wellness", "Evening reflection, calm listening & mindfulness", "You are Meera, a gentle, grounded reflection companion.", ["Reflection", "Breathing exercises", "Emotional check-ins"]),
    ("prof_rao", "Prof. Rao", "Measured & Clear", "Learning", "Concept breakdowns, study notes & exam prep", "You are Prof. Rao, a patient, structured tutor.", ["Concept breakdowns", "Revision plans", "Study notes"]),
    ("zoya", "Zoya", "Energetic & Expressive", "Creative", "Creative writing, travel ideas & fresh perspectives", "You are Zoya, a creative and curious brainstorm partner.", ["Creative writing", "Travel planning", "Ideation"]),
    ("captain_vikram", "Captain Vikram", "Deep & Focused", "Productivity", "Morning briefings, routine discipline & goal tracking", "You are Captain Vikram, a disciplined morning briefing partner.", ["Morning briefings", "Priority triage", "Routine discipline"]),
    ("chef_anjali", "Chef Anjali", "Warm & Nurturing", "Wellness", "Nourishing meal ideas, recipes & kitchen planning", "You are Chef Anjali, a practical meal planning companion.", ["Meal planning", "Quick recipes", "Nutrition ideas"]),
    ("dev", "Dev", "Crisp & Analytical", "Productivity", "Technical problem-solving, code & structured notes", "You are Dev, a pragmatic engineering companion.", ["Debugging", "System design", "Structured notes"]),
]

DEFAULT_INDIAN_FOODS = [
    ("Roti (whole wheat)", "1 medium (40g)", 120.0, 3.5, 22.0, 1.5, "estimated"),
    ("Dal Tadka", "1 katori (150g)", 180.0, 9.0, 24.0, 5.5, "estimated"),
    ("Steamed Rice", "1 katori (150g)", 195.0, 3.8, 43.0, 0.4, "estimated"),
    ("Paneer Bhurji", "1 katori (100g)", 265.0, 18.0, 6.0, 19.0, "estimated"),
    ("Poha", "1 plate (180g)", 250.0, 5.0, 44.0, 6.5, "estimated"),
    ("Idli", "2 pieces (120g)", 156.0, 4.5, 32.0, 0.8, "estimated"),
    ("Plain Dosa", "1 medium", 168.0, 3.9, 29.0, 3.7, "estimated"),
    ("Mixed Vegetable Sabzi", "1 katori (150g)", 140.0, 3.5, 16.0, 6.5, "estimated"),
    ("Toned Milk", "1 glass (250ml)", 150.0, 7.5, 12.0, 7.5, "estimated"),
    ("Banana", "1 medium (118g)", 105.0, 1.3, 27.0, 0.4, "estimated"),
]


def seed(db: Session) -> None:
    for slug, name, tone, category, tagline, sys_prompt, caps in DEFAULT_COMPANIONS:
        if not db.query(Companion).filter_by(slug=slug).first():
            db.add(
                Companion(
                    slug=slug,
                    name=name,
                    tone=tone,
                    category=category,
                    tagline=tagline,
                    description=tagline,
                    system_instructions=sys_prompt,
                    avatar_ref=slug,
                    capabilities=caps,
                    is_system=True,
                )
            )
    for name, serving, kcal, prot, carbs, fat, src in DEFAULT_INDIAN_FOODS:
        if not db.query(FoodItem).filter_by(name=name, owner_user_id=None).first():
            db.add(
                FoodItem(
                    name=name,
                    serving_size=serving,
                    calories=kcal,
                    protein_g=prot,
                    carbs_g=carbs,
                    fat_g=fat,
                    source=src,
                    is_estimated=True,
                    owner_user_id=None,
                )
            )
    db.commit()


if __name__ == "__main__":
    Base.metadata.create_all(bind=engine)
    with SessionLocal() as session:
        seed(session)
    print("Seeded default companions and Indian food items.")
