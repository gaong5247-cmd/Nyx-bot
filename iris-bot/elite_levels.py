# Extracted from Emin-G/elite-kakao edituser.py, MIT (see LICENSE.elite-kakao).
# Original commit 736df41c15284a41e319e37e4ef3acb8ff782ce5
next_exp = {}

def levelToStr(level: int) -> str:
    if level < 1 or level > 100:
        return "❌"

    if 1 <= level <= 10:
        return f"Lv.{level} 🔰"

    if 11 <= level <= 16:
        return f"Lv.{level} ⭐"

    if 17 <= level <= 22:
        return f"Lv.{level} ⭐⭐"

    if 23 <= level <= 28:
        return f"Lv.{level} ⭐⭐⭐"

    if 29 <= level <= 34:
        return f"Lv.{level} ⭐⭐⭐⭐"

    if 35 <= level <= 40:
        return f"Lv.{level} ⭐⭐⭐⭐⭐"

    if 41 <= level <= 49:
        return f"Lv.{level} 🌟⭐⭐⭐⭐"

    if 50 <= level <= 58:
        return f"Lv.{level} 🌟🌟⭐⭐⭐"

    if 59 <= level <= 67:
        return f"Lv.{level} 🌟🌟🌟⭐⭐"

    if 68 <= level <= 74:
        return f"Lv.{level} 🌟🌟🌟🌟⭐"

    if 75 <= level <= 81:
        return f"Lv.{level} 🌟🌟🌟🌟🌟"

    if 82 <= level <= 85:
        return f"✨🏅 Lv.{level} 🏅✨"

    if 86 <= level <= 90:
        return f"💫🏅 Lv.{level} 🏅💫"

    if 91 <= level <= 95:
        return f"💫🏆 Lv.{level} 🏆💫"

    if 96 <= level <= 97:
        return f"🌠🏆 Lv.{level} 🏆🌠"

    if 98 <= level <= 99:
        return f"💫🌠🏆 Lv.{level} 🏆🌠💫"

    if level == 100:
        return f"👑💫🏆 Lv.MAX 🏆💫👑"

    return "❌"  # 잘못된 레벨인 경우


def getNextExp(level: int) -> int:
    necessary_exp = 0

    if level in next_exp:
        return int(next_exp[level])

    # 레벨이 1 ~ 10인 경우
    if 1 <= level <= 10:
        necessary_exp = 50 + (10 * (level - 1))

    # 레벨이 11 ~ 40인 경우
    elif 11 <= level <= 40:
        necessary_exp = getNextExp(level - 1) + 50 + (15 * (level - 11)) + 90

    # 레벨이 41 ~ 80인 경우
    elif 41 <= level <= 80:
        necessary_exp = getNextExp(level - 1) + 100 + (25 * (level - 41)) + 435 + 90

    # 레벨이 81 ~ 90인 경우
    elif 81 <= level <= 90:
        necessary_exp = getNextExp(level - 1) * 1.2

    # 레벨이 91 ~ 95인 경우
    elif 91 <= level <= 95:
        necessary_exp = getNextExp(level - 1) * 1.5

    # 레벨이 96 ~ 97인 경우
    elif 96 <= level <= 97:
        necessary_exp = getNextExp(level - 1) * 2

    # 레벨이 98인 경우
    elif level == 98:
        necessary_exp = getNextExp(level - 1) * 3

    # 레벨이 99인 경우
    elif level == 99:
        necessary_exp = getNextExp(level - 1) * 5

    # 레벨이 100인 경우
    elif level == 100:
        necessary_exp = -1

    next_exp[level] = necessary_exp
    return int(necessary_exp)

