package com.launch.learningservice.service;

import com.launch.learningservice.game.GameEvents;
import static com.launch.learningservice.dto.TopicLibraryDtos.*;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class TopicLibraryService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public TopicLibraryService(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<TopicSummary> listTopics(Long studentId, String query, String subject) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String s = subject == null ? "" : subject.trim().toLowerCase();
        return jdbc.query("""
            SELECT t.id,t.slug,s.name subject,t.title,t.outcome,t.level,t.estimated_minutes,tv.id version_id,tv.version_number,
              COALESCE(p.status,'NOT_STARTED') progress_status,COALESCE(p.percent,0) progress_percent,COALESCE(p.needs_review,false) needs_review,
              EXISTS(SELECT 1 FROM bookmarks b WHERE b.student_id=? AND b.target_type='TOPIC' AND b.target_id=t.id::text) bookmarked
            FROM topics t JOIN subjects s ON s.id=t.subject_id
            JOIN topic_versions tv ON tv.topic_id=t.id AND tv.workflow_state='PUBLISHED'
            LEFT JOIN student_topic_progress p ON p.topic_id=t.id AND p.student_id=?
            WHERE t.archived_at IS NULL AND (?='' OR lower(t.title||' '||t.outcome||' '||s.name) LIKE '%'||?||'%')
              AND (?='' OR lower(s.slug)=?) ORDER BY s.sort_order,t.id
            """, (rs, n) -> new TopicSummary(rs.getLong("id"), rs.getString("slug"), rs.getString("subject"),
                rs.getString("title"), rs.getString("outcome"), rs.getString("level"), rs.getInt("estimated_minutes"),
                rs.getInt("version_number"), prerequisites(rs.getLong("id")), formats(rs.getLong("version_id")),
                new Progress(rs.getString("progress_status"), rs.getInt("progress_percent"), rs.getBoolean("needs_review"), rs.getLong("version_id")),
                rs.getBoolean("bookmarked")), studentId, studentId, q, q, s, s);
    }

    @Transactional(readOnly = true)
    public TopicDetail topic(String slug, Long studentId) {
        return jdbc.queryForObject("""
            SELECT t.id,t.slug,s.name subject,t.title,t.outcome,t.level,t.estimated_minutes,tv.id version_id,tv.version_number,
              tv.workflow_state,tv.completion_policy::text completion_policy,
              COALESCE(p.status,'NOT_STARTED') progress_status,COALESCE(p.percent,0) progress_percent,COALESCE(p.needs_review,false) needs_review,
              EXISTS(SELECT 1 FROM bookmarks b WHERE b.student_id=? AND b.target_type='TOPIC' AND b.target_id=t.id::text) bookmarked,
              COALESCE(n.content,'') my_note
            FROM topics t JOIN subjects s ON s.id=t.subject_id
            JOIN topic_versions tv ON tv.topic_id=t.id AND tv.workflow_state='PUBLISHED'
            LEFT JOIN student_topic_progress p ON p.topic_id=t.id AND p.student_id=?
            LEFT JOIN student_topic_notes n ON n.topic_id=t.id AND n.student_id=?
            WHERE t.slug=?
            """, (rs, n) -> {
                long topicId=rs.getLong("id"), versionId=rs.getLong("version_id");
                return new TopicDetail(topicId,rs.getString("slug"),rs.getString("subject"),rs.getString("title"),
                    rs.getString("outcome"),rs.getString("level"),rs.getInt("estimated_minutes"),rs.getInt("version_number"),
                    rs.getString("workflow_state"),map(rs.getString("completion_policy")),prerequisites(topicId),lessons(versionId),
                    resources(versionId),readings(versionId),practice(versionId),
                    new Progress(rs.getString("progress_status"),rs.getInt("progress_percent"),rs.getBoolean("needs_review"),versionId),
                    rs.getBoolean("bookmarked"),rs.getString("my_note"),activity(studentId,versionId));
            }, studentId,studentId,studentId,slug);
    }

    @Transactional(readOnly = true)
    public List<LearningPath> paths() {
        return jdbc.query("SELECT id,slug,title,description FROM learning_paths WHERE status='PUBLISHED' ORDER BY id", (rs,n) -> {
            long id=rs.getLong("id");
            List<String> slugs=jdbc.query("SELECT t.slug FROM learning_path_topics lpt JOIN topics t ON t.id=lpt.topic_id WHERE lpt.path_id=? ORDER BY lpt.position",(r,i)->r.getString(1),id);
            return new LearningPath(id,rs.getString("slug"),rs.getString("title"),rs.getString("description"),slugs);
        });
    }

    @Transactional
    public Progress saveProgress(Long studentId, Long topicId, ProgressRequest request) {
        int percent=Math.max(0,Math.min(100,request.percent()==null?0:request.percent()));
        String status=request.status()==null?(percent>=100?"COMPLETED":percent>0?"IN_PROGRESS":"NOT_STARTED"):request.status();
        Long version=request.contentVersion()!=null?request.contentVersion():jdbc.queryForObject("SELECT id FROM topic_versions WHERE topic_id=? AND workflow_state='PUBLISHED'",Long.class,topicId);
        jdbc.update("""
          INSERT INTO student_topic_progress(student_id,topic_id,content_version_id,status,percent,needs_review,started_at,completed_at,updated_at)
          VALUES(?,?,?,?,?,?,CASE WHEN ?>0 THEN now() END,CASE WHEN ?='COMPLETED' THEN now() END,now())
          ON CONFLICT(student_id,topic_id) DO UPDATE SET content_version_id=EXCLUDED.content_version_id,status=EXCLUDED.status,percent=EXCLUDED.percent,needs_review=EXCLUDED.needs_review,completed_at=CASE WHEN EXCLUDED.status='COMPLETED' THEN COALESCE(student_topic_progress.completed_at,now()) ELSE student_topic_progress.completed_at END,updated_at=now()
          """,studentId,topicId,version,status,percent,Boolean.TRUE.equals(request.needsReview()),percent,status);
        if ("COMPLETED".equals(status)) {
            GameEvents.send("TOPIC_COMPLETED", studentId, "topic:" + topicId, null);
        }
        return new Progress(status,percent,Boolean.TRUE.equals(request.needsReview()),version);
    }

    @Transactional
    public void saveActivity(Long studentId, Long resourceId, ActivityRequest request) {
        jdbc.update("""
          INSERT INTO resource_activity(student_id,resource_id,reviewed,review_label,last_position_seconds,last_opened_at) VALUES(?,?,?,?,?,now())
          ON CONFLICT(student_id,resource_id) DO UPDATE SET reviewed=EXCLUDED.reviewed,review_label=EXCLUDED.review_label,last_position_seconds=COALESCE(EXCLUDED.last_position_seconds,resource_activity.last_position_seconds),last_opened_at=now()
          """,studentId,resourceId,Boolean.TRUE.equals(request.reviewed()),request.label(),request.positionSeconds());
    }

    @Transactional
    public void saveNote(Long studentId, Long topicId, NoteRequest request) {
        jdbc.update("INSERT INTO student_topic_notes(student_id,topic_id,content,updated_at) VALUES(?,?,?,now()) ON CONFLICT(student_id,topic_id) DO UPDATE SET content=EXCLUDED.content,updated_at=now()",studentId,topicId,request.content()==null?"":request.content());
    }

    @Transactional
    public void bookmark(Long studentId, BookmarkRequest request) {
        if(request.saved()) jdbc.update("INSERT INTO bookmarks(student_id,target_type,target_id) VALUES(?,?,?) ON CONFLICT DO NOTHING",studentId,request.targetType(),request.targetId());
        else jdbc.update("DELETE FROM bookmarks WHERE student_id=? AND target_type=? AND target_id=?",studentId,request.targetType(),request.targetId());
    }

    @Transactional
    public Long attempt(Long studentId, AttemptRequest request) {
        Long version=jdbc.queryForObject("SELECT tv.id FROM practice_items pi JOIN lessons l ON l.id=pi.lesson_id JOIN topic_versions tv ON tv.id=l.topic_version_id WHERE pi.id=? AND tv.topic_id=?",Long.class,request.practiceId(),request.topicId());
        String method=request.evaluationMethod()==null?"SELF_CHECK":request.evaluationMethod();
        if(!List.of("EXECUTED_TESTS","RUBRIC_REVIEW","AI_FEEDBACK","SELF_CHECK","HUMAN_REVIEW").contains(method)) throw new IllegalArgumentException("Unsupported evaluation method");
        String label=request.evaluationLabel()==null?("SELF_CHECK".equals(method)?"Self-check — no code was executed":method.replace('_',' ')):request.evaluationLabel();
        return jdbc.queryForObject("INSERT INTO practice_attempts(student_id,practice_item_id,content_version_id,answer_text,evaluation_method,evaluation_label,score,feedback) VALUES(?,?,?,?,?,?,?,?) RETURNING id",Long.class,studentId,request.practiceId(),version,request.answer(),method,label,request.score(),request.feedback());
    }

    @Transactional
    public DraftResult createDraft(TopicDraftRequest request) {
        Long subjectId=jdbc.queryForObject("SELECT id FROM subjects WHERE slug=?",Long.class,request.subjectSlug());
        Long topicId=jdbc.queryForObject("INSERT INTO topics(subject_id,slug,title,outcome,level,estimated_minutes,stable_key) VALUES(?,?,?,?,?,?,?) RETURNING id",Long.class,subjectId,request.slug(),request.title(),request.outcome(),request.level(),request.estimatedMinutes(),request.subjectSlug()+"."+request.slug());
        Long versionId=jdbc.queryForObject("INSERT INTO topic_versions(topic_id,version_number,workflow_state,completion_policy) VALUES(?,1,'DRAFT','{}'::jsonb) RETURNING id",Long.class,topicId);
        return new DraftResult(topicId,versionId,"DRAFT");
    }

    @Transactional
    public WorkflowResult transition(Long versionId, String action) {
        String current=jdbc.queryForObject("SELECT workflow_state FROM topic_versions WHERE id=? FOR UPDATE",String.class,versionId);
        Map<String,String> allowed=Map.of("DRAFT","PREVIEW","PREVIEW","IN_REVIEW","IN_REVIEW","PUBLISHED","PUBLISHED","ARCHIVED","ARCHIVED","DRAFT");
        String next=allowed.get(current);
        if(next==null||!next.equals(action)) throw new IllegalArgumentException("Allowed next state from "+current+" is "+next);
        jdbc.update("UPDATE topic_versions SET workflow_state=?,reviewed_at=CASE WHEN ?='IN_REVIEW' THEN now() ELSE reviewed_at END,published_at=CASE WHEN ?='PUBLISHED' THEN now() ELSE published_at END WHERE id=?",next,next,next,versionId);
        return new WorkflowResult(versionId,next);
    }

    private List<String> prerequisites(long topicId){return jdbc.query("SELECT p.title FROM topic_prerequisites tp JOIN topics p ON p.id=tp.prerequisite_topic_id WHERE tp.topic_id=? ORDER BY p.id",(r,n)->r.getString(1),topicId);}
    private List<String> formats(long versionId){return jdbc.query("SELECT DISTINCT resource_type FROM resources r JOIN lessons l ON l.id=r.lesson_id WHERE l.topic_version_id=? UNION SELECT 'NOTES' UNION SELECT 'PRACTICE'",(r,n)->r.getString(1),versionId);}
    private List<Lesson> lessons(long versionId){return jdbc.query("SELECT * FROM lessons WHERE topic_version_id=? ORDER BY position",(r,n)->new Lesson(r.getLong("id"),r.getString("stable_key"),r.getString("title"),r.getInt("position"),r.getInt("estimated_minutes"),r.getString("reviewed_note_markdown"),r.getString("sources_markdown"),offset(r.getTimestamp("last_reviewed_at"))),versionId);}
    private List<Resource> resources(long versionId){return jdbc.query("SELECT r.* FROM resources r JOIN lessons l ON l.id=r.lesson_id WHERE l.topic_version_id=? AND r.resource_type IN ('VIDEO','PLAYLIST') ORDER BY l.position,r.position",(r,n)->new Resource(r.getLong("id"),r.getLong("lesson_id"),r.getString("resource_type"),r.getString("title"),r.getString("provider"),r.getString("external_id"),r.getString("external_url")!=null?r.getString("external_url"):r.getString("hosted_asset_key"),r.getString("language"),integer(r,"duration_seconds"),r.getBoolean("captions_available"),r.getBoolean("transcript_available"),r.getString("requirement"),r.getString("permission_type"),r.getString("rights_note"),r.getString("availability"),r.getString("playback_tracking"),offset(r.getTimestamp("last_checked_at"))),versionId);}
    private List<Reading> readings(long versionId){return jdbc.query("SELECT ra.id,ra.lesson_id,b.id book_id,b.title,b.author,b.edition,b.language,ra.chapter_reference,ra.page_range,ra.importance,b.access_type,b.source_url,b.rights_note FROM reading_assignments ra JOIN books b ON b.id=ra.book_id JOIN lessons l ON l.id=ra.lesson_id WHERE l.topic_version_id=? ORDER BY l.position,ra.position",(r,n)->new Reading(r.getLong("id"),r.getLong("lesson_id"),r.getLong("book_id"),r.getString("title"),r.getString("author"),r.getString("edition"),r.getString("language"),r.getString("chapter_reference"),r.getString("page_range"),r.getString("importance"),r.getString("access_type"),r.getString("source_url"),r.getString("rights_note")),versionId);}
    private List<Practice> practice(long versionId){return jdbc.query("SELECT pi.* FROM practice_items pi JOIN lessons l ON l.id=pi.lesson_id WHERE l.topic_version_id=? ORDER BY l.position,pi.position",(r,n)->new Practice(r.getLong("id"),r.getLong("lesson_id"),r.getString("practice_type"),r.getString("prompt"),map(r.getString("specification")),r.getString("evaluation_method"),r.getBoolean("required")),versionId);}
    private Map<String,Object> activity(Long studentId,long versionId){Map<String,Object> out=new LinkedHashMap<>();jdbc.query("SELECT a.* FROM resource_activity a JOIN resources r ON r.id=a.resource_id JOIN lessons l ON l.id=r.lesson_id WHERE a.student_id=? AND l.topic_version_id=?",rs->{out.put(String.valueOf(rs.getLong("resource_id")),Map.of("reviewed",rs.getBoolean("reviewed"),"label",rs.getString("review_label")==null?"":rs.getString("review_label"),"positionSeconds",rs.getObject("last_position_seconds")==null?0:rs.getInt("last_position_seconds")));},studentId,versionId);return out;}
    private Map<String,Object> map(String value){try{return value==null?Map.of():json.readValue(value,new TypeReference<Map<String,Object>>(){});}catch(Exception e){return Map.of();}}
    private static OffsetDateTime offset(Timestamp t){return t==null?null:t.toInstant().atOffset(ZoneOffset.UTC);}
    private static Integer integer(java.sql.ResultSet rs,String name)throws java.sql.SQLException{Object value=rs.getObject(name);return value==null?null:rs.getInt(name);}
}
