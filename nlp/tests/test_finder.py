import pytest


def names(finder, text):
    return {found.skill.name for found in finder.find(text)}


@pytest.mark.parametrize(
    "written, skill",
    [
        ("ReactJS", "React"),
        ("Postgres", "PostgreSQL"),
        ("K8s", "Kubernetes"),
        ("HTML5", "HTML"),
        ("CSS3", "CSS"),
        ("REST APIs", "REST API"),
        ("C#", "C#"),
        ("C++", "C++"),
        ("Node.js", "Node.js"),
        ("CI/CD", "CI/CD"),
    ],
)
def test_other_spellings(finder, written, skill):
    assert names(finder, f"Skills: {written}, and more") == {skill}


def test_longest_name_wins(finder):
    assert names(finder, "Built an app with React Native") == {"React Native"}


def test_java_is_not_javascript(finder):
    assert names(finder, "JavaScript") == {"JavaScript"}


@pytest.mark.parametrize(
    "text",
    ["We go to the park", "Go through the list", "They react quickly", "You will excel here", "Every spring we meet"],
)
def test_everyday_words_are_not_skills(finder, text):
    assert names(finder, text) == set()


@pytest.mark.parametrize(
    "text",
    [
        "I have no experience with Docker",
        "No Docker experience",
        "I have never worked with Docker",
        "I haven't used Docker yet",
    ],
)
def test_denied_skills_are_left_out(finder, text):
    assert "Docker" not in names(finder, text)


def test_denial_ends_at_but(finder):
    assert names(finder, "No experience with Docker but daily work with Git") == {"Git"}


def test_name_wrapped_over_two_lines(finder):
    assert names(finder, "I know machine\nlearning") == {"Machine learning"}


def test_list_lines_are_not_joined(finder):
    assert names(finder, "Machine\nLearning") != {"Machine learning"}


def test_mentions_point_into_the_text(finder):
    text = "Tools\n- Docker and Git\n- docker again"
    docker = next(found for found in finder.find(text) if found.skill.name == "Docker")
    assert [text[start:end] for start, end, _ in docker.mentions] == ["Docker", "docker"]
    assert docker.mentions[0][2] == "Docker and Git"


def test_other_wording_of_a_known_skill(finder):
    # No list has this exact name
    assert "operate forklift" in names(finder, "Skills\nForklift")


def test_less_close_wording_keeps_its_own_words(finder):
    assert "performance management" in names(finder, "Skills\nPerformance management")


def test_meaning_respects_denial(finder):
    assert names(finder, "- No experience with performance management") == set()


def test_plain_sentence_has_no_skills(finder):
    assert names(finder, "The office is close to the station and has a garden.") == set()


def test_mentions_are_in_text_order(finder):
    found = finder.find("Skills\nPerformance management\nDocker\nForklift\nGit")
    starts = [entry.mentions[0][0] for entry in found]
    assert len(starts) == 4 and starts == sorted(starts)


def test_meaning_does_not_depend_on_the_other_phrases(finder):
    meaning, phrase = finder._meaning, "talent acquisition"
    alone = meaning.vectors([phrase])[0]
    together = meaning.vectors([phrase, "friendly bakery team in the city centre", "forklift"])[0]
    assert (alone == together).all()


def test_main_name_wins_when_two_skills_share_it(finder):
    # ESCO also lists this as another name of "use logical reasoning"
    assert names(finder, "critical thinking") == {"Critical thinking"}
