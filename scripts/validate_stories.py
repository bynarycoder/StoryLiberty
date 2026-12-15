#!/usr/bin/env python3
"""Check the bundled story graph without requiring Android or an emulator."""
import json
from pathlib import Path

folder = Path(__file__).resolve().parents[1] / 'app/src/main/assets/stories'
files = sorted(folder.glob('*.json'))
assert files, 'No bundled stories found'
for path in files:
    story = json.loads(path.read_text(encoding='utf-8'))
    assert story['id'] == path.name, f'{path.name}: story ID must match asset filename'
    assert story.get('genre', '').strip(), f'{path.name}: missing genre'
    nodes = story['nodes']
    by_id = {node['id']: node for node in nodes}
    assert len(by_id) == len(nodes), f'{path.name}: duplicate node ID'
    assert story['startNode'] in by_id, f'{path.name}: missing start node'
    assert any(not node.get('choices') for node in nodes), f'{path.name}: no ending'
    for node in nodes:
        assert node.get('text', '').strip(), f'{path.name}: empty passage {node["id"]}'
        for choice in node.get('choices', []):
            assert choice.get('text', '').strip(), f'{path.name}: empty choice in {node["id"]}'
            assert choice['next'] in by_id, f'{path.name}: missing target {choice["next"]}'
    visited, todo = set(), [story['startNode']]
    while todo:
        current = todo.pop()
        if current in visited:
            continue
        visited.add(current)
        todo.extend(c['next'] for c in by_id[current].get('choices', []))
    assert visited == set(by_id), f'{path.name}: unreachable nodes {set(by_id) - visited}'
    print(f'{path.name}: {len(nodes)} reachable scenes; all choices have valid targets')
