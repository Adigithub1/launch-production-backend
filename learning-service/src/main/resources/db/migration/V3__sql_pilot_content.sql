-- Ten reviewed SQL topics and one connected sales-analysis project.
INSERT INTO subjects(slug,name,description,sort_order) VALUES
('sql','SQL','Query, validate and explain relational data.',1)
ON CONFLICT(slug) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description;

WITH s AS (SELECT id FROM subjects WHERE slug='sql')
INSERT INTO topics(subject_id,slug,title,outcome,level,estimated_minutes,stable_key)
SELECT s.id,v.slug,v.title,v.outcome,v.level,v.minutes,v.stable_key FROM s CROSS JOIN (VALUES
('sql-select','SQL SELECT','Retrieve only the columns and rows needed for an analysis.','Beginner',35,'sql.select'),
('sql-filter-sort','Filter and sort','Build reproducible slices with WHERE, ORDER BY and LIMIT.','Beginner',40,'sql.filter-sort'),
('sql-aggregates','Aggregates','Summarise business measures with COUNT, SUM and AVG.','Beginner',45,'sql.aggregates'),
('sql-group-by','GROUP BY and HAVING','Create grouped metrics and filter groups correctly.','Beginner',45,'sql.group-by'),
('sql-joins','SQL Joins','Combine related tables and explain unmatched rows.','Beginner',60,'sql.joins'),
('sql-subqueries-cte','Subqueries and CTEs','Decompose a multi-step analysis into readable query stages.','Intermediate',55,'sql.subqueries-cte'),
('sql-window-functions','Window functions','Rank and compare rows without collapsing their detail.','Intermediate',65,'sql.window-functions'),
('sql-dates','Dates and cohorts','Build reliable calendar and cohort calculations.','Intermediate',50,'sql.dates'),
('sql-data-quality','Data quality checks','Detect duplicates, missing keys and invalid business values.','Intermediate',55,'sql.data-quality'),
('sql-performance','Query performance','Read an execution plan and make evidence-based improvements.','Intermediate',70,'sql.performance')
) AS v(slug,title,outcome,level,minutes,stable_key)
ON CONFLICT(slug) DO UPDATE SET title=EXCLUDED.title,outcome=EXCLUDED.outcome,level=EXCLUDED.level,estimated_minutes=EXCLUDED.estimated_minutes;

INSERT INTO topic_prerequisites(topic_id,prerequisite_topic_id)
SELECT t.id,p.id FROM (VALUES
('sql-filter-sort','sql-select'),('sql-aggregates','sql-filter-sort'),('sql-group-by','sql-aggregates'),('sql-joins','sql-select'),('sql-subqueries-cte','sql-aggregates'),('sql-window-functions','sql-group-by'),('sql-dates','sql-filter-sort'),('sql-data-quality','sql-group-by'),('sql-performance','sql-joins')
) v(topic_slug,prerequisite_slug) JOIN topics t ON t.slug=v.topic_slug JOIN topics p ON p.slug=v.prerequisite_slug
ON CONFLICT DO NOTHING;

INSERT INTO topic_versions(topic_id,version_number,workflow_state,completion_policy,reviewed_by,reviewed_at,published_at)
SELECT id,1,'PUBLISHED','{"supportedFormatRequired":true,"requiredPracticeCount":1,"optionalResourcesAffectCompletion":false}'::jsonb,'LAUNCH SQL faculty',TIMESTAMPTZ '2026-11-17 00:00:00+05:30',TIMESTAMPTZ '2026-11-17 00:00:00+05:30'
FROM topics WHERE subject_id=(SELECT id FROM subjects WHERE slug='sql')
ON CONFLICT(topic_id,version_number) DO NOTHING;

INSERT INTO lessons(topic_version_id,stable_key,title,position,estimated_minutes,reviewed_note_markdown,sources_markdown,last_reviewed_at)
SELECT tv.id,t.stable_key||'.core',t.title||' — core lesson',1,t.estimated_minutes,
'## What you will learn\n'||t.outcome||E'\n\n## Why it matters\nUse this skill in the connected sales-analysis project.\n\n## Explanation\nStart from the intended result grain, write the smallest correct query, and verify edge cases.\n\n## Worked example\n```sql\nSELECT region, SUM(total_amount) FROM sales GROUP BY region;\n```\n\n## Common mistake\nA successful query is not proof that the result is valid.\n\n## Small practice task\nWrite and explain one query for the topic.\n\n## Summary\nExplain the result shape and checks before optimising.',
'Original LAUNCH SQL pilot note. Reviewed 2026-11-17.',TIMESTAMPTZ '2026-11-17 00:00:00+05:30'
FROM topic_versions tv JOIN topics t ON t.id=tv.topic_id WHERE tv.version_number=1
ON CONFLICT(topic_version_id,stable_key) DO NOTHING;

INSERT INTO resources(lesson_id,resource_type,title,provider,external_url,language,duration_seconds,captions_available,transcript_available,requirement,permission_type,rights_note,availability,playback_tracking,last_checked_at,position)
SELECT l.id,'VIDEO',t.title||': visual walkthrough','YouTube','https://www.youtube.com/results?search_query='||replace(t.slug,'-','+'),'English',720,TRUE,FALSE,'SUPPLEMENTARY','EXTERNAL_LINK','External provider link; no hosted copy.','AVAILABLE','MANUAL_REVIEW',TIMESTAMPTZ '2026-11-17 00:00:00+05:30',1
FROM lessons l JOIN topic_versions tv ON tv.id=l.topic_version_id JOIN topics t ON t.id=tv.topic_id
WHERE NOT EXISTS (SELECT 1 FROM resources r WHERE r.lesson_id=l.id AND r.resource_type='VIDEO');

INSERT INTO books(isbn,title,author,edition,language,publisher,source_url,access_type,rights_note)
SELECT '9781492090397','SQL Pocket Guide','Alice Zhao','4th edition','English','O''Reilly Media','https://www.oreilly.com/library/view/sql-pocket-guide/9781492090397/','EXTERNAL_LINK','Publisher link; no hosted copy.'
WHERE NOT EXISTS (SELECT 1 FROM books WHERE isbn='9781492090397');

INSERT INTO reading_assignments(lesson_id,book_id,chapter_reference,importance,position)
SELECT l.id,b.id,t.title,'FURTHER_READING',1 FROM lessons l JOIN topic_versions tv ON tv.id=l.topic_version_id JOIN topics t ON t.id=tv.topic_id CROSS JOIN books b
WHERE b.isbn='9781492090397' ON CONFLICT DO NOTHING;

INSERT INTO practice_items(lesson_id,practice_type,prompt,specification,evaluation_method,required,position)
SELECT l.id,CASE WHEN t.slug IN ('sql-select','sql-joins','sql-window-functions','sql-performance') THEN 'SQL' ELSE 'EXPLANATION' END,
'Apply '||t.title||' to the regional sales data and explain how you checked the result.',
jsonb_build_object('answerGuide',t.outcome,'executionAvailable',false),'SELF_CHECK',TRUE,1
FROM lessons l JOIN topic_versions tv ON tv.id=l.topic_version_id JOIN topics t ON t.id=tv.topic_id
WHERE NOT EXISTS (SELECT 1 FROM practice_items p WHERE p.lesson_id=l.id);

INSERT INTO learning_paths(slug,title,description,status) VALUES
('data-analyst-foundations','Data Analyst Foundations','A six-topic route from retrieval to joined analysis.','PUBLISHED'),
('data-engineer-sql-core','Data Engineer SQL Core','Reusable SQL for reliable pipelines and performance.','PUBLISHED')
ON CONFLICT(slug) DO NOTHING;

INSERT INTO learning_path_topics(path_id,topic_id,position,required)
SELECT p.id,t.id,v.position,TRUE FROM (VALUES
('data-analyst-foundations','sql-select',1),('data-analyst-foundations','sql-filter-sort',2),('data-analyst-foundations','sql-aggregates',3),('data-analyst-foundations','sql-group-by',4),('data-analyst-foundations','sql-joins',5),('data-analyst-foundations','sql-data-quality',6),
('data-engineer-sql-core','sql-select',1),('data-engineer-sql-core','sql-joins',2),('data-engineer-sql-core','sql-subqueries-cte',3),('data-engineer-sql-core','sql-window-functions',4),('data-engineer-sql-core','sql-data-quality',5),('data-engineer-sql-core','sql-performance',6)
) v(path_slug,topic_slug,position) JOIN learning_paths p ON p.slug=v.path_slug JOIN topics t ON t.slug=v.topic_slug
ON CONFLICT DO NOTHING;

INSERT INTO project_topic_links(project_key,milestone_key,topic_id,relation_type)
SELECT 'sales-analysis',v.milestone,t.id,'APPLIES' FROM (VALUES
('profile-input','sql-select'),('profile-input','sql-data-quality'),('regional-revenue','sql-aggregates'),('regional-revenue','sql-group-by'),('customer-coverage','sql-joins'),('monthly-trend','sql-dates'),('monthly-trend','sql-window-functions')
) v(milestone,topic_slug) JOIN topics t ON t.slug=v.topic_slug ON CONFLICT DO NOTHING;

-- Populate these exact mappings only after a human confirms each roadmap node's outcome.
INSERT INTO legacy_course_topic_map(roadmap_key,node_key,topic_id,reviewed_by)
SELECT v.roadmap_key,v.node_key,t.id,'LAUNCH migration pilot' FROM (VALUES
('data-analyst','sql-select','sql-select'),('data-analyst','sql-joins','sql-joins'),('data-engineer','sql-joins','sql-joins'),('data-engineer','sql-data-quality','sql-data-quality')
) v(roadmap_key,node_key,topic_slug) JOIN topics t ON t.slug=v.topic_slug ON CONFLICT DO NOTHING;

UPDATE learning_courses lc SET topic_id=m.topic_id,migrated_to_topic_at=now()
FROM legacy_course_topic_map m WHERE lower(lc.roadmap_key)=lower(m.roadmap_key) AND lc.node_key=m.node_key AND lc.topic_id IS NULL;

-- Preserve the highest confirmed legacy progress per student/topic; keep the original learning_courses rows for audit and rollback.
INSERT INTO student_topic_progress(student_id,topic_id,content_version_id,status,percent,needs_review,started_at,completed_at,updated_at)
SELECT lc.student_id,lc.topic_id,tv.id,
CASE WHEN max(COALESCE(lc.progress,0))>=100 OR bool_or(lc.status='COMPLETED') THEN 'COMPLETED' WHEN max(COALESCE(lc.progress,0))>0 THEN 'IN_PROGRESS' ELSE 'NOT_STARTED' END,
max(COALESCE(lc.progress,0)),FALSE,
CASE WHEN max(COALESCE(lc.progress,0))>0 THEN now() END,
CASE WHEN max(COALESCE(lc.progress,0))>=100 OR bool_or(lc.status='COMPLETED') THEN now() END,now()
FROM learning_courses lc JOIN topic_versions tv ON tv.topic_id=lc.topic_id AND tv.workflow_state='PUBLISHED'
WHERE lc.topic_id IS NOT NULL GROUP BY lc.student_id,lc.topic_id,tv.id
ON CONFLICT(student_id,topic_id) DO UPDATE SET percent=GREATEST(student_topic_progress.percent,EXCLUDED.percent),status=CASE WHEN student_topic_progress.status='COMPLETED' OR EXCLUDED.status='COMPLETED' THEN 'COMPLETED' WHEN student_topic_progress.status='IN_PROGRESS' OR EXCLUDED.status='IN_PROGRESS' THEN 'IN_PROGRESS' ELSE 'NOT_STARTED' END,updated_at=now();
