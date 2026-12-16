package com.rocksky.msboard.ai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ToolSpec(
    val name: String,
    val description: String,
    val props: Map<String, String> = emptyMap()
)

object AiToolCatalog {

    val TOOL_SPECS: List<ToolSpec> = listOf(
        // === 1. WRITING, TYPOGRAPHY & HINDI/ENGLISH CONTENT (12) ===
        ToolSpec("analyze_board_image", "Visually capture and analyze the current whiteboard canvas, attached PNG/JPG images, maps, diagrams, or handwritten equations."),
        ToolSpec("inspect_board_layout", "Inspect all board items' exact pixel bounding boxes, detect overlaps/dock-clipping/undersized diagrams, and get fix hints before finalizing."),
        ToolSpec("add_text", "Write text on board at (x,y) with any of 50 fonts", mapOf("text" to "string", "x" to "number", "y" to "number", "color" to "string", "fontSizeSp" to "number", "bold" to "boolean", "font" to "string")),
        ToolSpec("add_heading", "Write large bold title heading with optional font", mapOf("text" to "string", "x" to "number", "y" to "number", "color" to "string", "font" to "string")),
        ToolSpec("add_subheading", "Write medium subheading with optional font", mapOf("text" to "string", "x" to "number", "y" to "number", "color" to "string", "font" to "string")),
        ToolSpec("add_bullet_list", "Write bulleted list on board", mapOf("title" to "string", "items" to "string", "x" to "number", "y" to "number")),
        ToolSpec("add_numbered_steps", "Write numbered solution steps", mapOf("title" to "string", "steps" to "string", "x" to "number", "y" to "number")),
        ToolSpec("add_sticky_note", "Place colored sticky note (yellow/blue/green/pink)", mapOf("text" to "string", "x" to "number", "y" to "number", "noteColor" to "string")),
        ToolSpec("add_callout_box", "Draw bordered highlight callout box with text", mapOf("title" to "string", "text" to "string", "x" to "number", "y" to "number", "color" to "string")),
        ToolSpec("add_formula_card", "Write highlighted math/science formula card", mapOf("name" to "string", "formula" to "string", "x" to "number", "y" to "number")),
        ToolSpec("add_definition_card", "Write term and definition card", mapOf("term" to "string", "definition" to "string", "x" to "number", "y" to "number")),
        ToolSpec("add_hindi_text", "Write Hindi Devanagari text on board with optional font", mapOf("text" to "string", "x" to "number", "y" to "number", "color" to "string", "fontSizeSp" to "number", "font" to "string")),
        ToolSpec("edit_text_item", "Update existing text item by id from BOARD_JSON", mapOf("id" to "number", "newText" to "string")),
        ToolSpec("replace_or_delete_text", "Find a specific existing text item on the board by matching text (or id) and either delete ONLY that text item or replace it at the exact same (x, y) position with newText, optional color, fontSizeSp, and font—WITHOUT clearing the page.", mapOf("matchText" to "string", "id" to "number", "newText" to "string", "deleteOnly" to "boolean", "color" to "string", "fontSizeSp" to "number", "font" to "string")),
        ToolSpec("translate_board_region", "Translate text visible on board screenshot (Hindi/English/any language) and place translated text at exact normalized screen coordinates (normX, normY in 0.0..1.0) with matching background cover.", mapOf("translatedText" to "string", "normX" to "number", "normY" to "number", "itemId" to "number", "fontSizeSp" to "number", "colorHex" to "string", "bgColorHex" to "string", "font" to "string")),
        ToolSpec("resize_text_item", "Change font size of existing text item", mapOf("id" to "number", "scale" to "number")),

        // === 2. STEP-BY-STEP QUESTION SOLVING & ASSESSMENT (10) ===
        ToolSpec("solve_math_equation", "Write step-by-step math solution on board", mapOf("question" to "string", "steps" to "string", "answer" to "string", "x" to "number", "y" to "number")),
        ToolSpec("solve_quadratic", "Solve ax^2+bx+c=0 with steps and plot parabola", mapOf("a" to "number", "b" to "number", "c" to "number", "x" to "number", "y" to "number")),
        ToolSpec("solve_linear_system", "Solve 2x2 linear equations with steps", mapOf("a1" to "number", "b1" to "number", "c1" to "number", "a2" to "number", "b2" to "number", "c2" to "number")),
        ToolSpec("solve_trigonometry", "Solve trig problem & draw labeled right triangle", mapOf("base" to "number", "height" to "number", "unit" to "string")),
        ToolSpec("solve_geometry_mensuration", "Calculate area/perimeter/volume & draw shape", mapOf("shape" to "string", "dim1" to "number", "dim2" to "number", "unit" to "string")),
        ToolSpec("solve_physics_numerical", "Write Given, Formula, Calculation, Answer with units", mapOf("given" to "string", "formula" to "string", "calculation" to "string", "answer" to "string")),
        ToolSpec("solve_chemistry_equation", "Write balanced chemical equation & reaction type", mapOf("equation" to "string", "reactionType" to "string", "explanation" to "string")),
        ToolSpec("create_quiz_mcq", "Place formatted MCQ question with A/B/C/D options", mapOf("question" to "string", "optA" to "string", "optB" to "string", "optC" to "string", "optD" to "string", "x" to "number", "y" to "number")),
        ToolSpec("show_answer_reveal", "Place green answer card on board", mapOf("answer" to "string", "x" to "number", "y" to "number")),
        ToolSpec("check_board_work", "Annotate board items with checkmarks or corrections", mapOf("id" to "number", "feedback" to "string", "isCorrect" to "boolean")),

        // === 3. SCALE-ACCURATE MATH & GEOMETRY DIAGRAMS (14) ===
        ToolSpec("draw_scaled_line", "Draw exact scaled line in cm/m with label", mapOf("lengthCm" to "number", "unit" to "string", "label" to "string", "x" to "number", "y" to "number", "angleDeg" to "number")),
        ToolSpec("draw_triangle_sss", "Draw exact triangle from 3 side lengths (cm/m)", mapOf("aCm" to "number", "bCm" to "number", "cCm" to "number", "unit" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_right_triangle", "Draw right-angled triangle with 90 deg mark & sides", mapOf("baseCm" to "number", "heightCm" to "number", "unit" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_circle_radius", "Draw circle with exact radius (cm/m) & center O", mapOf("radiusCm" to "number", "unit" to "string", "showDiameter" to "boolean", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_angle_protractor", "Draw exact angle in degrees with arc & rays", mapOf("angleDeg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_rectangle_dims", "Draw rectangle with length, width & area labels", mapOf("lengthCm" to "number", "widthCm" to "number", "unit" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_polygon_regular", "Draw regular n-sided polygon with side label", mapOf("sides" to "number", "sideCm" to "number", "unit" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_parallel_transversal", "Draw parallel lines cut by transversal", mapOf("angleDeg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_coordinate_plane", "Draw X-Y coordinate axes grid", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_number_line_range", "Draw number line with min/max labels", mapOf("minVal" to "number", "maxVal" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_venn_diagram", "Draw 2 or 3 circle labeled Venn diagram", mapOf("labelA" to "string", "labelB" to "string", "labelC" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_bar_chart", "Draw labeled bar chart from comma-separated labels & values", mapOf("title" to "string", "labels" to "string", "values" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_pie_chart", "Draw pie chart with percentages & legend", mapOf("title" to "string", "labels" to "string", "values" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_3d_solid_labeled", "Draw 3D Cube/Cylinder/Cone with dimension labels", mapOf("solid" to "string", "dimLabel" to "string", "cx" to "number", "cy" to "number")),

        // === 4. PHYSICS DIAGRAMS (14) ===
        ToolSpec("draw_free_body_diagram", "Draw FBD of mass with N, mg, F, friction vectors", mapOf("massKg" to "number", "angleDeg" to "number", "showFriction" to "boolean", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_inclined_plane", "Draw inclined plane with angle, block & force vectors", mapOf("angleDeg" to "number", "massKg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_circuit_diagram", "Draw series or parallel circuit with Battery, R, Bulb, Ammeter", mapOf("mode" to "string", "voltageV" to "number", "resistorOhm" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_ray_diagram_lens", "Draw convex/concave lens optical ray diagram", mapOf("lensType" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_ray_diagram_mirror", "Draw concave/convex mirror ray diagram", mapOf("mirrorType" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_pendulum_diagram", "Draw simple pendulum with length L, mass m, angle", mapOf("lengthM" to "number", "massKg" to "number", "angleDeg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_projectile_motion", "Draw projectile parabola with u, theta, Hmax, Range", mapOf("velocityMs" to "number", "angleDeg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_pulley_system", "Draw pulley with hanging masses m1 and m2", mapOf("m1Kg" to "number", "m2Kg" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_wave_diagram", "Draw transverse wave with Crest, Trough, Lambda, Amplitude", mapOf("amplitude" to "number", "wavelength" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_magnetic_field", "Draw N-S bar magnet with magnetic field lines", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_prism_dispersion", "Draw glass prism dispersing white light into VIBGYOR", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_ohm_law_graph", "Draw linear V-I Ohm's law graph with slope R", mapOf("resistanceOhm" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_spring_mass", "Draw spring-mass oscillator with F=-kx", mapOf("massKg" to "number", "kNm" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_collision_diagram", "Draw 1D elastic/inelastic collision of two masses", mapOf("m1Kg" to "number", "u1Ms" to "number", "m2Kg" to "number", "u2Ms" to "number", "cx" to "number", "cy" to "number")),

        // === 5. BIOLOGY & CHEMISTRY DIAGRAMS (14) ===
        ToolSpec("draw_plant_cell", "Draw labeled Plant Cell (Cell wall, Vacuole, Nucleus, Chloroplast)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_animal_cell", "Draw labeled Animal Cell (Membrane, Nucleus, Mitochondria)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_human_heart_diagram", "Draw labeled 4-chamber Human Heart with Aorta & Vena Cava", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_neuron_diagram", "Draw labeled Neuron (Dendrites, Soma, Axon, Myelin)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_flower_parts", "Draw labeled Flower anatomy (Stigma, Anther, Petal, Ovary)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_dna_double_helix", "Draw labeled DNA Double Helix with base pairs", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_photosynthesis_cycle", "Draw Photosynthesis diagram (Sun, CO2, H2O -> Glucose+O2)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_water_cycle", "Draw Water Cycle diagram (Evaporation, Condensation, Rain)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_human_eye_diagram", "Draw labeled Human Eye (Cornea, Lens, Retina, Optic Nerve)", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_atom_bohr_model", "Draw Bohr atomic model with exact K/L/M electron shells", mapOf("symbol" to "string", "atomicNumber" to "number", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_periodic_element_card", "Draw element card with atomic number, symbol & mass", mapOf("symbol" to "string", "name" to "string", "atomicNumber" to "number", "mass" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_chemical_bond", "Draw ionic or covalent bond diagram", mapOf("formula" to "string", "bondType" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("draw_ph_scale", "Draw 0-14 color-coded pH scale", mapOf("cx" to "number", "cy" to "number")),
        ToolSpec("draw_food_chain", "Draw food chain with arrows from comma-separated organisms", mapOf("items" to "string", "cx" to "number", "cy" to "number")),

        // === 6. GENERAL SHAPES, TABLES, MIND MAPS & ANNOTATIONS (12) ===
        ToolSpec("add_shape", "Draw basic shape (CIRCLE, RECTANGLE, TRIANGLE, ARROW, STAR, LINE, ELLIPSE, ROUNDED_RECT, SPEECH_BUBBLE)", mapOf("shape" to "string", "startX" to "number", "startY" to "number", "endX" to "number", "endY" to "number", "color" to "string", "dashed" to "boolean")),
        ToolSpec("draw_inside_shape", "Measure an existing drawn shape/circle/stroke on the board (by targetStrokeId, or auto-pick the largest drawn shape) and draw a requested shape (TRIANGLE, CIRCLE, RECTANGLE, SQUARE, STAR, PENTAGON, HEXAGON, ELLIPSE, ROUNDED_RECT) or text STRICTLY inside its actual inner contour with clean margin so ZERO corners poke outside.", mapOf("targetStrokeId" to "number", "shape" to "string", "text" to "string", "color" to "string", "marginPx" to "number")),
        ToolSpec("draw_freehand_path", "Draw custom polyline from comma-separated x,y pairs", mapOf("points" to "string", "color" to "string", "width" to "number")),
        ToolSpec("draw_arrow_connector", "Draw arrow connecting (x1,y1) to (x2,y2)", mapOf("x1" to "number", "y1" to "number", "x2" to "number", "y2" to "number", "color" to "string")),
        ToolSpec("draw_highlight_box", "Draw translucent highlight rectangle around area", mapOf("x" to "number", "y" to "number", "w" to "number", "h" to "number", "color" to "string")),
        ToolSpec("circle_around_item", "Draw red/blue highlight circle around an item from BOARD_JSON", mapOf("itemType" to "string", "id" to "number", "color" to "string")),
        ToolSpec("underline_item", "Underline a text item from BOARD_JSON", mapOf("id" to "number", "color" to "string")),
        ToolSpec("create_table", "Draw table grid at (x,y)", mapOf("rows" to "number", "cols" to "number", "x" to "number", "y" to "number")),
        ToolSpec("fill_table_cell", "Write text inside a table cell (row, col)", mapOf("tableX" to "number", "tableY" to "number", "row" to "number", "col" to "number", "text" to "string")),
        ToolSpec("create_mind_map", "Draw colorful radial mind map with curved branches & optional sub-points (e.g. branches='Force: Push|Pull, Energy: Kinetic|Potential, Work, Power')", mapOf("topic" to "string", "branches" to "string")),
        ToolSpec("create_flowchart", "Draw top-to-bottom flowchart from comma-separated steps", mapOf("steps" to "string", "cx" to "number", "startY" to "number")),
        ToolSpec("create_timeline", "Draw horizontal timeline from comma-separated events", mapOf("events" to "string", "cy" to "number")),
        ToolSpec("create_comparison_tchart", "Draw 2-column T-chart comparing two concepts", mapOf("leftTitle" to "string", "rightTitle" to "string", "leftPoints" to "string", "rightPoints" to "string")),

        // === 7. LIVE SEARCH, WIKIPEDIA, MATH & 3D MODELS (6) ===
        ToolSpec("web_search", "Search live web & instant knowledge for facts, dates, GK, definitions", mapOf("query" to "string")),
        ToolSpec("wikipedia_summary", "Fetch Wikipedia summary in English (en) or Hindi (hi)", mapOf("topic" to "string", "lang" to "string")),
        ToolSpec("evaluate_math_expr", "Calculate exact numerical result of math expression", mapOf("expression" to "string")),
        ToolSpec("convert_units", "Convert units (cm, m, km, mm, kg, g, C, F, K, deg, rad)", mapOf("value" to "number", "fromUnit" to "string", "toUnit" to "string")),
        ToolSpec("plot_function", "Plot math function like sin(x), cos(x), x^2, x^3 on X-Y axes", mapOf("expression" to "string", "centerX" to "number", "centerY" to "number")),
        ToolSpec("draw_3d_object", "Draw true 3D perspective-projected & shaded object directly on board (cube, cuboid, sphere, globe, saturn, torus, dna_helix, atom, cylinder, cone, pyramid, house)", mapOf("kind" to "string", "cx" to "number", "cy" to "number", "sizePx" to "number", "yawDeg" to "number", "pitchDeg" to "number", "color" to "string", "label" to "string")),
        ToolSpec("draw_3d_surface", "Plot 3D math surface z = f(x, y) with X/Y/Z 3D axes & depth colors (e.g. sin(x)*cos(y), x*x-y*y, sin(r)/r)", mapOf("expression" to "string", "cx" to "number", "cy" to "number", "sizePx" to "number", "yawDeg" to "number", "pitchDeg" to "number")),
        ToolSpec("draw_3d_mesh", "Draw ANY custom 3D wireframe/object from 3D vertices x,y,z;... and edges 0-1,1-2,...", mapOf("vertices" to "string", "edges" to "string", "cx" to "number", "cy" to "number", "sizePx" to "number", "yawDeg" to "number", "pitchDeg" to "number", "color" to "string", "label" to "string")),
        ToolSpec("search_and_load_3d_model", "Search Sketchfab & place real interactive 3D model on board", mapOf("query" to "string")),

        // === 8. BOARD ITEM SIZE, POSITION, COLOR & PEN CONTROL (12) ===
        ToolSpec("move_item", "Move item (stroke, text, image, 3d) by dx, dy", mapOf("itemType" to "string", "id" to "number", "dx" to "number", "dy" to "number")),
        ToolSpec("resize_item", "Resize/scale item (stroke, text, image, 3d) by scale factor (e.g. 1.5 or 0.7)", mapOf("itemType" to "string", "id" to "number", "scale" to "number")),
        ToolSpec("recolor_item", "Change color of stroke or text item", mapOf("itemType" to "string", "id" to "number", "color" to "string")),
        ToolSpec("duplicate_item", "Duplicate existing stroke or text item", mapOf("itemType" to "string", "id" to "number")),
        ToolSpec("lock_item", "Lock or unlock an item on the board", mapOf("itemType" to "string", "id" to "number", "locked" to "boolean")),
        ToolSpec("delete_item", "Delete item (stroke, text, image, 3d) by id", mapOf("itemType" to "string", "id" to "number")),
        ToolSpec("clear_page", "Clear all items on the current whiteboard page", emptyMap()),
        ToolSpec("set_pen_color", "Change active pen color using ANY #FFRRGGBB hex code (e.g. #FFFFD700 for golden) OR color name (golden, crimson, emerald, sky, neon_pink, rainbow, white, black)", mapOf("color" to "string")),
        ToolSpec("set_brush_size", "Change active pen stroke size (2..32)", mapOf("size" to "number")),
        ToolSpec("set_pen_style", "Switch pen style (NORMAL, BRUSH, PENCIL, MARKER, HIGHLIGHTER, NEON, CALLIGRAPHY, LASER)", mapOf("style" to "string")),
        ToolSpec("set_pen_opacity", "Set pen opacity (0.1 to 1.0)", mapOf("opacity" to "number")),
        ToolSpec("change_background", "Change board background theme (WHITE, DARK_SLATE, BLACKBOARD, LIGHT_GRID, GRAPH_PAPER, DOTTED, RULED, ISOMETRIC) OR ANY custom #FFRRGGBB hex color / color name (e.g. #FFFFD700, golden, emerald, navy, crimson)", mapOf("background" to "string")),

        // === 9. PAGE, VIEWPORT & EXPORT CONTROL (8) ===
        ToolSpec("create_page", "Create and switch to a new board page", mapOf("title" to "string")),
        ToolSpec("switch_page", "Switch to page number (1-based)", mapOf("pageNumber" to "number")),
        ToolSpec("rename_page", "Rename current page title", mapOf("title" to "string")),
        ToolSpec("list_pages", "List all whiteboard pages with page numbers, titles and item counts", emptyMap()),
        ToolSpec("open_page", "Open/switch to page number (1-based)", mapOf("pageNumber" to "number")),
        ToolSpec("delete_page", "Delete page by 1-based pageNumber (or current page if omitted)", mapOf("pageNumber" to "number")),
        ToolSpec("search_science_images", "Search 500+ bundled Class 9-12 Biology, Chemistry, Physics diagram images", mapOf("query" to "string", "subject" to "string")),
        ToolSpec("insert_science_image", "Insert a crisp Class 9-12 Science diagram image onto the board", mapOf("query" to "string", "x" to "number", "y" to "number", "sizeDp" to "number")),
        ToolSpec("zoom_canvas", "Set board zoom (0.5 to 3.0)", mapOf("zoom" to "number")),
        ToolSpec("reset_viewport", "Reset board zoom to 1.0 and pan to 0,0", emptyMap()),
        ToolSpec("toggle_split_mode", "Enable or disable split screen board mode", mapOf("enabled" to "boolean")),
        ToolSpec("create_qa_ppt", "Create paired 5-row Question + Answer slides (auto-paginated for 5, 10, 12, 15+ items with Q.1/Ans.1 numbering). Use mode='translation' or 'grammar' for Translation/Grammar exercises (light blue Translation + Answer templates), or mode='questions' for chapter/topic Question-Answer sets (Dark Blue Questions + Answer templates). itemsJson: JSON array [{\"question\":\"...\",\"answer\":\"...\"}]", mapOf("topic" to "string", "mode" to "string", "itemsJson" to "string", "font" to "string", "autoExportPptx" to "boolean")),
        ToolSpec("create_quiz_ppt", "Create a multi-slide 16:9 Quiz PPTX using the permanent blue-and-white Quiz Time template on every question slide, placing each question in the question panel and options A/B/C/D inside their exact answer bars, and exporting a real editable .pptx file. questionsJson: JSON array [{\"question\":\"...\",\"optA\":\"...\",\"optB\":\"...\",\"optC\":\"...\",\"optD\":\"...\",\"answer\":\"A\",\"timeSec\":30}] (set timeSec per question based on difficulty: 20-30s quick recall, 45-60s reasoning/science, 60-90s+ math numericals)", mapOf("topic" to "string", "questionsJson" to "string", "includeAnswerKey" to "boolean", "autoExportPptx" to "boolean")),
        ToolSpec("launch_quiz_battle", "Launch the full-screen 2-player Split-Screen Quiz Battle Arena! Use this whenever the user asks for a Quiz Battle, 1v1 quiz, or battle between two players. Set player1Name and player2Name if specified (otherwise default to 'Player 1' and 'Player 2'), timePerQuestionSec (default 30), and questionsJson: JSON array [{\"question\":\"...\",\"optA\":\"...\",\"optB\":\"...\",\"optC\":\"...\",\"optD\":\"...\",\"answer\":\"A\",\"timeSec\":30}] (set timeSec per question based on difficulty: 20-30s quick recall, 45-60s reasoning/science, 60-90s+ math numericals).", mapOf("topic" to "string", "player1Name" to "string", "player2Name" to "string", "timePerQuestionSec" to "number", "questionsJson" to "string")),
        ToolSpec("start_ppt_outline", "Initialize a strict sequential PPT outline & lock Slide 1 as the active slide before generating slides one by one.", mapOf("topic" to "string", "subject" to "string", "className" to "string", "outlineJson" to "string")),
        ToolSpec("generate_next_ppt_slide", "Generate, validate, repair, and LOCK a single active slide (COMPLETE -> VALIDATE -> LOCK -> NEXT SLIDE). Never modifies already locked slides.", mapOf("slideNumber" to "number", "templateId" to "string", "fieldsJson" to "string", "diagramQuery" to "string", "model3dQuery" to "string")),
        ToolSpec("finalize_and_export_ppt", "Validate the complete sequential PPT deck, return to Slide 1, and export editable PPTX.", mapOf("autoExportPptx" to "boolean")),
        ToolSpec("create_smart_ppt", "Create a multi-slide 16:9 editable PowerPoint presentation using MsBoard's glossy 3D glass PPT Templates (tpl_01_topic_intro, tpl_02_key_points, tpl_03_3d_showcase, tpl_04_diagram_kp, and tpl_05..tpl_10). Combine different templates across slides! slidesJson: JSON array [{\"templateId\":\"tpl_01_topic_intro\",\"fields\":{\"topic_title\":\"...\",\"about_topic\":\"...\",\"kp_1\":\"...\",\"kp_2\":\"...\",\"kp_3\":\"...\",\"kp_4\":\"...\",\"quick_fact\":\"...\"},\"diagramQuery\":\"...\",\"model3dQuery\":\"...\"}]", mapOf("topic" to "string", "subject" to "string", "className" to "string", "slidesJson" to "string", "autoExportPptx" to "boolean")),
        ToolSpec("create_ppt_deck", "AI PPT Maker with 54 Science/Math/SST/General templates (e.g. sci_bio_neon, sci_physics_quantum, sci_chem_periodic, math_geom_blueprint, math_trig_navy, sst_history_parchment, sst_geo_atlas, sst_polity_navy, sst_econ_slate, dark_pro, light_clean, chalkboard, modern_purple). slidesJson: JSON array of slides [{\"title\":\"...\",\"subtitle\":\"...\",\"bullets\":[\"...\"],\"diagram\":\"...\",\"callout\":\"...\",\"font\":\"headline\"}]", mapOf("topic" to "string", "templateId" to "string", "theme" to "string", "slidesJson" to "string", "autoExportPptx" to "boolean")),
        ToolSpec("export_pptx", "Export all board pages as PPTX presentation", emptyMap()),

        // === 10. CLASSROOM UTILITIES & HUD TOOLS (6) ===
        ToolSpec("start_timer", "Open and start classroom countdown/stopwatch timer in seconds (auto-stops at target seconds)", mapOf("seconds" to "number")),
        ToolSpec("control_stopwatch", "Full control over Stopwatch: action=start|pause|resume|reset|lap, optional autoStopAfterSec (e.g. 10 for 10-second run)", mapOf("action" to "string", "autoStopAfterSec" to "number")),
        ToolSpec("draw_geometry_proof", "Draw shaded, labeled math geometry proof diagram (triangle_altitudes for ΔABC with BE/CF altitudes, congruent_triangles, circle_tangent, quadrilateral)", mapOf("figureType" to "string", "title" to "string", "labels" to "string", "cx" to "number", "cy" to "number")),
        ToolSpec("open_calculator", "Open scientific keypad calculator on board", emptyMap()),
        ToolSpec("open_random_picker", "Open random student picker wheel", emptyMap()),
        ToolSpec("open_scoreboard", "Open classroom team scoreboard", emptyMap()),
        ToolSpec("toggle_spotlight", "Toggle focus spotlight overlay", emptyMap()),
        ToolSpec("toggle_curtain", "Toggle screen shade curtain overlay", emptyMap()),
        ToolSpec("insert_map", "Insert an HD country or Indian state map onto the board at x, y (or position: left, center, right)", mapOf("query" to "string", "position" to "string", "x" to "number", "y" to "number")),
        ToolSpec("draw_outline", "Draw a glowing highlight/outline box or circle around a board region or item", mapOf("shape" to "string", "x" to "number", "y" to "number", "width" to "number", "height" to "number", "color" to "string")),
        ToolSpec("undo_board", "Undo the last board action", emptyMap()),
        ToolSpec("redo_board", "Redo the last undone board action", emptyMap()),
        ToolSpec("set_tool", "Switch active toolbar tool (PEN, ERASER, SELECT, SHAPES, GEOMETRY) and optional penMode (NORMAL, STAR_PEN, HIGHLIGHTER)", mapOf("tool" to "string", "penMode" to "string")),
        ToolSpec("open_browser", "Open the built-in Google Browser popup on the board", emptyMap()),
        ToolSpec("open_maps", "Open the Country & Indian States Maps picker", emptyMap()),
        ToolSpec("open_games", "Open Classroom Games hub", emptyMap()),
        ToolSpec("open_dice", "Open 3D Dice Roller tool", emptyMap()),
        ToolSpec("toggle_ruler", "Show or hide interactive Ruler geometry tool", emptyMap()),
        ToolSpec("toggle_protractor", "Show or hide interactive Protractor geometry tool", emptyMap()),
        ToolSpec("toggle_setsquare", "Show or hide interactive Set Square geometry tool", emptyMap()),
        ToolSpec("toggle_compass", "Show or hide interactive Compass geometry tool", emptyMap()),
        ToolSpec("toggle_plotter", "Show or hide interactive Function Plotter tool", emptyMap()),
        ToolSpec("open_perfect_circle", "Open the Perfect Circle challenge game on the board", emptyMap()),
        ToolSpec("close_utility_tool", "Close an open utility window (stopwatch, calculator, browser, maps, games, dice, scoreboard, picker, perfect_circle, all)", mapOf("tool" to "string")),
        ToolSpec("toggle_presentation", "Toggle fullscreen Presentation mode", emptyMap()),
        ToolSpec("search_blueprints", "Search 1,170+ built-in 2D vector blueprints (animals, birds, marine, insects, dinosaurs, fruits, vegetables, plants, food, anime, cartoons, superheroes, people/characters, scenery/sky/clouds/road, vehicles, landmarks, architecture, anatomy, science, chemistry atoms, space/interstellar, electronics, tools, music, sports, everyday)", mapOf("query" to "string", "category" to "string")),
        ToolSpec("draw_blueprint", "Draw any of the 1,170+ built-in accurate 2D vector blueprints onto the board by name (e.g. Goku, Naruto, Tanjiro, Motu, Patlu, Doraemon, Spider-Man, Iron Man, Thor, Boy, Girl, Elephant, Apple, Taj Mahal, Rocket, Road, Cloud, Interstellar Black Hole)", mapOf("name" to "string", "x" to "number", "y" to "number", "sizePx" to "number", "showLabels" to "boolean")),
        ToolSpec("insert_periodic_elements", "Crop and insert real HD+ Periodic Table element cards onto the board by symbol, atomic number, or name (e.g. 'H, O' or 'Na, Cl' or 'Au' or '1, 6, 8')", mapOf("elements" to "string", "x" to "number", "y" to "number")),
        ToolSpec("draw_art_design", "Draw decorative art, patterns, or paintings on the board (mandala, starburst, sunset_landscape, floral_border, geometric_art, gradient_wave)", mapOf("style" to "string", "cx" to "number", "cy" to "number", "sizePx" to "number", "color" to "string")),
        ToolSpec("open_periodic_table", "Open the interactive Periodic Table tool on the board", emptyMap()),
        ToolSpec("send_ppt_to_class", "Inspect the current board/PPT pages, pick a short crisp 2-4 word title (e.g. 'Cell Biology', 'Force & Motion'), and send the PPT to classroom students.", mapOf("title" to "string", "className" to "string"))
    )

    private val CORE_QA_TOOLS = setOf(
        "launch_quiz_battle",
        "web_search",
        "wikipedia_summary",
        "evaluate_math_expr",
        "analyze_board_image",
        "draw_blueprint"
    )

    fun hasBoardOrActionIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        val keywords = listOf(
            "board", "page", "screen", "canvas", "draw", "write", "likho", "banao", "bana",
            "dikhao", "diagram", "3d", "ppt", "slide", "deck", "presentation", "clear", "delete",
            "remove", "hata", "hatao", "replace", "badal", "jagah", "text", "move", "resize", "edit", "layout", "map", "periodic", "element",
            "stopwatch", "timer", "graph", "plot", "chart", "pie", "bar", "venn", "number line",
            "geometry", "triangle", "circle", "triangle", "rectangle", "square", "star", "andar", "inside", "angle", "polygon", "proof", "solve", "equation",
            "quiz", "battle", "bana", "again", "karao", "quiz battle", "battle", "1v1", "mcq", "sticky", "callout", "formula", "definition", "heading", "bullet",
            "hindi", "color", "pen", "brush", "background", "theme", "zoom", "undo", "redo",
            "save", "search", "wiki", "youtube", "browser", "mind map", "art", "mandala", "blueprint",
            "image", "photo", "science", "cell", "animal", "character", "kholo", "chala", "start",
            "stop", "reset", "check", "dekho", "inspect", "highlight", "outline", "theorem", "pythagoras", "perimeter", "area", "volume", "radius", "diameter", "chord", "tangent", "sin", "cos", "tan", "quadratic", "parabola", "bisector", "congruent", "isosceles", "equilateral", "hypotenuse", "mensuration", "trigonometry", "coordinate", "cylinder", "cone", "sphere", "cube", "send", "bhej", "bhj", "class", "student", "translate", "translation", "anuvad", "hindi me", "english me", "bhasha", "language", "karke de"
        )
        return keywords.any { q.contains(it) }
    }

    private val PPT_ONLY_TOOLS = setOf("create_ppt_deck", "create_smart_ppt", "export_pptx", "create_presentation")

    fun hasPptIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        return listOf("ppt", "presentation", "powerpoint", "slides", "slide deck", "deck bana", "deck create", "quiz", "mcq", "question", "translation", "translat", "grammar", "exercise")
            .any { q.contains(it) }
    }

    private val QUIZ_BATTLE_TOOLS = setOf("launch_quiz_battle", "web_search", "evaluate_math_expr")
    private val UTILITY_TOOLS = setOf(
        "launch_quiz_battle", "control_stopwatch", "open_science_lab", "open_games_window",
        "open_dice_window", "open_calculator", "web_search", "wikipedia_summary", "evaluate_math_expr"
    )

    fun buildOpenAiToolsJsonForPrompt(prompt: String): JSONArray {
        val q = prompt.lowercase()
        val isQuizBattle = q.contains("battle") || q.contains("1v1") ||
            (q.contains("quiz") && !q.contains("ppt") && !q.contains("slide") && !q.contains("presentation"))
        val isBoardDrawOrEdit = listOf(
            "draw", "sketch", "diagram", "board", "page", "clear", "delete", "erase", "move",
            "resize", "color", "pen", "brush", "shape", "circle", "triangle", "rectangle",
            "angle", "3d", "model", "map", "periodic", "mind map", "translate", "text",
            "write", "likh", "banao", "lagao", "image", "photo", "blueprint", "geometry", "proof"
        ).any { q.contains(it) }

        val allowedSubset: Set<String>? = when {
            isQuizBattle && !isBoardDrawOrEdit -> QUIZ_BATTLE_TOOLS
            !hasBoardOrActionIntent(prompt) -> CORE_QA_TOOLS
            !hasPptIntent(prompt) && !isBoardDrawOrEdit -> UTILITY_TOOLS
            else -> null
        }

        if (allowedSubset == null) return buildOpenAiToolsJson(includePpt = hasPptIntent(prompt))
        val arr = JSONArray()
        for (spec in TOOL_SPECS) {
            if (spec.name !in allowedSubset) continue
            val propObj = JSONObject()
            spec.props.forEach { (k, t) -> propObj.put(k, JSONObject().put("type", t)) }
            arr.put(
                JSONObject()
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", spec.name)
                            .put("description", spec.description)
                            .put(
                                "parameters",
                                JSONObject()
                                    .put("type", "object")
                                    .put("properties", propObj)
                            )
                    )
            )
        }
        return arr
    }

    fun buildOpenAiToolsJson(includePpt: Boolean = false): JSONArray {
        val arr = JSONArray()
        for (spec in TOOL_SPECS) {
            if (!includePpt && spec.name in PPT_ONLY_TOOLS) continue
            val propObj = JSONObject()
            spec.props.forEach { (k, t) -> propObj.put(k, JSONObject().put("type", t)) }
            arr.put(
                JSONObject()
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", spec.name)
                            .put("description", spec.description)
                            .put(
                                "parameters",
                                JSONObject()
                                    .put("type", "object")
                                    .put("properties", propObj)
                            )
                    )
            )
        }
        return arr
    }

    fun buildGeminiDeclarationsJson(includePpt: Boolean = false): JSONArray {
        val arr = JSONArray()
        for (spec in TOOL_SPECS) {
            if (!includePpt && spec.name in PPT_ONLY_TOOLS) continue
            val propObj = JSONObject()
            spec.props.forEach { (k, t) -> propObj.put(k, JSONObject().put("type", t.uppercase())) }
            arr.put(
                JSONObject()
                    .put("name", spec.name)
                    .put("description", spec.description)
                    .put(
                        "parameters",
                        JSONObject()
                            .put("type", "OBJECT")
                            .put("properties", propObj)
                    )
            )
        }
        return arr
    }

    fun webSearch(query: String): String {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        // Try DuckDuckGo Instant Answer API first, then fallback to Wikipedia Search
        val ddg = runCatching {
            val url = URL("https://api.duckduckgo.com/?q=$q&format=json&no_html=1&skip_disambig=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "MsBoard-Android/1.0")
            }
            val text = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val obj = JSONObject(text)
            val abs = obj.optString("AbstractText", "").trim()
            val ans = obj.optString("Answer", "").trim()
            when {
                ans.isNotBlank() -> ans
                abs.isNotBlank() -> abs
                else -> ""
            }
        }.getOrDefault("")
        if (ddg.isNotBlank()) return ddg

        return wikipediaSummary(query, "en")
    }

    fun wikipediaSummary(topic: String, lang: String = "en"): String {
        val cleanLang = if (lang.lowercase().startsWith("hi")) "hi" else "en"
        val enc = URLEncoder.encode(topic.trim(), "UTF-8")
        return runCatching {
            // Search first to get canonical title
            val searchUrl = URL("https://$cleanLang.wikipedia.org/w/api.php?action=opensearch&search=$enc&limit=1&namespace=0&format=json")
            val sConn = (searchUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "MsBoard-Android/1.0")
            }
            val sArr = JSONArray(sConn.inputStream.bufferedReader().readText())
            sConn.disconnect()
            val title = sArr.optJSONArray(1)?.optString(0, "")?.ifBlank { topic } ?: topic
            val titleEnc = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
            val sumUrl = URL("https://$cleanLang.wikipedia.org/api/rest_v1/page/summary/$titleEnc")
            val conn = (sumUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "MsBoard-Android/1.0")
            }
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val obj = JSONObject(body)
            obj.optString("extract", "No summary found.").take(700)
        }.getOrElse { "Search unavailable (${it.message ?: "offline"})." }
    }
}
