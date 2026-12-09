# -*- coding: utf-8 -*-
import shutil, os, copy
from docx import Document
from docx.shared import Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

SRC = '/Users/zeng/Downloads/03 学生用-湖北商贸学院本科毕业论文（设计）开题报告.docx'
OUT = '/Users/zeng/Desktop/毕业设计项目/开题报告-曾明威-智能仓储管理系统.docx'

shutil.copyfile(SRC, OUT)
doc = Document(OUT)
body = doc.element.body

# ---------- 1. 删除所有标注框/文本框（含红字说明） ----------
for tag in ('w:drawing', 'w:pict'):
    for el in body.findall('.//' + qn(tag)):
        parent = el.getparent()
        if parent is not None:
            parent.remove(el)

# ---------- 2. 删除红字与说明性文字 ----------
KEYWORDS = [
    '学生填写，老师审查', '全文小四号', '学院全称', '双导师中文分号隔开',
    '如：21XX本1', '如：21XX本（全称）', '表格内填写的内容', '表格外边框',
    '包括国内外研究', '此处进度安排', '切勿直接照搬', '学院可根据专业特点',
    '此处文献可以在任务书', '指导老师应针对', '组织开题答辩的学院',
    '对开题报告的研究内容进一步细化', '与任务书安排一致',
    '内容：（用word写', '格式：表格内填写的内容',
]
for r in list(body.findall('.//' + qn('w:r'))):
    rPr = r.find(qn('w:rPr'))
    red = False
    if rPr is not None:
        c = rPr.find(qn('w:color'))
        if c is not None and (c.get(qn('w:val')) or '').upper() in ('FF0000', 'F00'):
            red = True
        h = rPr.find(qn('w:highlight'))
        if h is not None and (h.get(qn('w:val')) or '').lower() not in ('none', ''):
            red = True
    txt = ''.join(t.text or '' for t in r.findall(qn('w:t')))
    if red or any(k in txt for k in KEYWORDS) or ('示例' in txt and not txt.strip('示例').strip()):
        r.getparent().remove(r)

# ---------- 3. 写入格式工具 ----------
def style_run(run, bold=False):
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.font.bold = bold
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.insert(0, rFonts)
    rFonts.set(qn('w:ascii'), 'Times New Roman')
    rFonts.set(qn('w:hAnsi'), 'Times New Roman')
    rFonts.set(qn('w:eastAsia'), '仿宋')
    rFonts.set(qn('w:cs'), 'Times New Roman')

def style_para(p, bold=False, indent=True, hang=False):
    pf = p.paragraph_format
    pf.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    pf.space_before = Pt(0)
    pf.space_after = Pt(0)
    pf.line_spacing = Pt(23)
    if hang:
        pf.left_indent = Pt(18)
        pf.first_line_indent = Pt(-18)
    elif indent:
        pf.first_line_indent = Pt(24)
    else:
        pf.first_line_indent = Pt(0)

def add_para(cell, text, bold=False, indent=True, hang=False):
    p = cell.add_paragraph()
    style_para(p, bold, indent, hang)
    style_run(p.add_run(text))
    return p

def clear_after(cell, keep_idx):
    for p in cell.paragraphs[keep_idx + 1:]:
        p._element.getparent().remove(p._element)

def fill_header(cell, text):
    for p in cell.paragraphs[1:]:
        p._element.getparent().remove(p._element)
    p = cell.paragraphs[0]
    for r in list(p.runs):
        r._element.getparent().remove(r._element)
    style_para(p, indent=False)
    p.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    style_run(p.add_run(text))

# ---------- 4. 封面信息 ----------
t1 = doc.tables[0]
t2 = doc.tables[1]
fill_header(t1.rows[0].cells[1], '计算机科学与技术学院')
fill_header(t1.rows[0].cells[3], '王淼')
fill_header(t1.rows[0].cells[5], '助教')
fill_header(t1.rows[1].cells[1], '25计科b1')
fill_header(t1.rows[1].cells[3], '曾明威')
fill_header(t1.rows[1].cells[5], '25302080901122')
fill_header(t1.rows[2].cells[1], '基于Spring Boot+Vue的智能仓储管理系统的设计与实现')

# ---------- 5. 一、研究目的和意义 ----------
c = t1.rows[3].cells[0]
clear_after(c, 0)

P = [
'（一）研究目的', False,
'随着电子商务与制造业的快速发展，仓储已成为企业供应链运转的核心环节，承担着物料接收、存放、拣选与配送等关键职能。商品种类与库存规模的持续膨胀，使仓储作业的信息量与管理复杂度迅速上升，而传统以人工台账、Excel表格和纸质单据为主的管理方式已难以适应业务节奏，仓储管理的信息化与智能化由此成为行业共识。',
'目前，中小型仓储企业在库存与作业管理上仍存在四方面突出问题：一是库存数据滞后，出入库记录依赖人工抄录与二次录入，账面数量与实际库存经常不一致，盘点往往需要停业清点；二是流程缺少约束与追溯，收货、上架、拣货、发货等环节以口头交接为主，出现差异时难以定位责任环节；三是并发场景下缺乏可靠的库存扣减机制，多用户同时出库容易产生超卖与负库存；四是缺少安全库存预警与统计看板，管理者难以掌握库存结构，补货决策长期依赖个人经验。上述问题直接推高了差错率与人力成本，制约了中小仓储企业的服务能力与扩张空间。',
'与此同时，市面上的商业仓储管理系统（WMS）多面向大型企业设计，功能繁杂、实施费用高、部署与运维依赖专业团队，其业务模型与中小仓储的轻量化需求并不匹配；而部分开源方案虽成本较低，却普遍存在功能不完整、缺少中文单据体系与权限控制的问题。因此，面向中小仓储场景设计一套功能完整、成本可控、易于部署的仓储管理系统具有较强的现实必要性。',
'基于上述需求，本课题以“基于Spring Boot+Vue的智能仓储管理系统”为选题，采用前后端分离的B/S架构，完整开展需求分析、系统设计、系统实现与系统测试。具体目标包括：以商品、分类、库位等主档数据为基础建立规范的基础数据体系；实现入库收货上架与出库拣货发货的单据化全流程管理，使每一次库存变动均有单据、有流水、可追溯；通过数据库条件扣减与乐观锁机制保证并发场景下库存不被扣减为负，杜绝超卖；通过盘点单与库存流水对账建立账实一致的校验闭环；通过安全库存阈值与工作台看板实现库存预警与结构分析；通过移动作业页面支持仓管员使用PDA扫码完成现场作业；并引入大模型AI助手，以自然语言方式查询库存、解释单据与生成补货建议，降低系统的使用门槛。',
'通过上述工作，本课题期望形成一套可在中小仓储企业直接部署应用的系统成果，验证其在功能完整性、数据一致性与运行稳定性方面达到预期要求，并为同类前后端分离管理系统的设计与实现提供可复用的技术方案与工程经验。',
'（二）研究意义',
'1.理论意义',
'（1）填补空白：现有仓储管理系统的研究成果多集中于自动化立体库、自动导引车调度与大型企业的深度定制，针对中小仓储“低成本、轻量化、业务流程闭环”的系统性设计研究相对薄弱。本课题以完整开发流程为主线，形成面向中小场景的功能模型、数据模型与关键机制设计，可在一定程度上填补该方向的研究空白，并为相关理论模型提供可验证的工程样本。',
'（2）推动发展：本课题将前后端分离架构、数据库事务控制、乐观锁并发控制、库存流水审计与大模型辅助交互等方法组合应用于仓储业务，探讨Web开发技术与管理业务规则耦合的一般方法，可为同类垂直业务系统的架构选型与一致性设计提供思路借鉴，推动开源技术栈在中小企业信息化中的落地研究。',
'（3）创新贡献：本课题提出并实现“条件扣减—乐观锁—库存流水”相结合的库存一致性控制思路，将库存校验、扣减与留痕在同一事务内完成；同时探索将大模型助手接入真实业务数据与接口的轻量化路径，使智能能力从独立问答走向与业务操作的协同，为中小型系统的智能化改造提供新的实现范式。',
'2.实践意义',
'（1）实际应用：系统可直接部署于中小仓储企业，替代人工台账与分散表格，实现库存实时化、单据电子化与作业流程化。仓管员可通过PDA扫码完成收货、上架、拣货与盘点，管理人员可通过看板掌握库存结构与预警信息，从而降低差错率、缩短作业时间、减少重复录入的人力投入。',
'（2）行业影响：本课题形成的低成本、易部署方案可降低中小仓储企业信息化建设的门槛与试错成本，为同类企业提供可复制的样板；其模块化设计也便于向电商仓、制造业备件库、校园与医院物资库等场景延伸，促进仓储服务向精细化、数字化方向转型。',
'（3）社会效益：系统的应用有助于减少纸质单据与重复录入，提升物流环节的资源利用效率；对学校而言，课题成果可作为软件工程、数据库与Web开发课程的综合实践案例；对学生本人而言，通过完整参与需求分析、系统设计、编码实现与测试验证，能够系统提升工程实践能力与职业素养，增强就业竞争力。',
]
for i, s in enumerate(P):
    add_para(c, s, bold=(i == 0 or s in ('（二）研究意义', '1.理论意义', '2.实践意义')))

# ---------- 6. 二、国内外研究现状 ----------
c = t1.rows[4].cells[0]
clear_after(c, 0)

P = [
'（一）国内研究现状',
'国内围绕仓储管理系统的研究已从早期的单机台账程序发展到以Web技术为核心的信息系统，并逐步向物联网感知、微服务架构与人工智能辅助方向延伸。从技术路线看，Java语言配合前后端分离框架已成为主流选择，研究成果覆盖基础资料管理、出入库作业、库存查询与报表统计等主要业务环节。',
'在系统实现层面，王玉魁等[1]针对生产制造企业的仓储信息化需求，采用前后端分离模式，前端基于Vue、后端基于Spring Boot并通过RESTful API完成数据交互，实现了用户管理、基础资料、库存管理以及库存记录的编辑与查询等功能，验证了该技术组合在中小规模仓储业务中的可行性；王魁生与杨柳[2]针对单体架构在业务扩展与系统升级中可扩展性差、变更周期长的问题，引入微服务与容器化技术，基于Spring Cloud完成服务划分与治理，提升了系统的低耦合性与可扩展性；吕志强[3]从Vue前端开发框架出发，总结了组件化开发、路由管理与权限控制在管理系统中的实现方法；朱嘉涵等[4]基于NodeJS与VueJS开发船舶机务管理系统，进一步说明前后端分离模式在行业管理系统中的适用性。上述成果为本课题的技术选型提供了直接依据，但其论述多集中于功能实现与架构描述，对库存并发扣减、账实一致等关键业务约束的设计与验证讨论不足。',
'在感知与行业定制层面，李川与刘洲洲[5]以中小企业仓储为应用背景，利用K210人脸识别模块完成身份鉴别、RFID技术识别物品信息，并采用C#与SQL Server构建库存管理系统，实现出入库管理、物品管理、库存盘点与数据统计报表；陶奉春[6]基于无线传感器网络设计工厂仓库管理系统，强化了仓储环境与货物状态的采集能力；邓庆野等[7]面向机床行业库房类型多样、物料多品种小批量、业务高定制化的特点，设计了一体化智能仓储管理系统，功能覆盖出入库管理、库内库存管理、主业务数据管理、条码标识体系与数据可视化，并通过开放式API柔性对接SAP、MES等系统。此类研究显著提升了仓储的自动化与可视化水平，但普遍依赖RFID、传感器等硬件投入，实施成本较高，且多采用C#、嵌入式等异构技术栈，难以在缺乏硬件条件的中小仓储企业直接复制。',
'在智能化与性能优化层面，朱永琴与马民生[8]针对仓储系统在动态响应、设备协同与能耗控制方面的挑战，提出由物理感知、边缘计算与云端决策构成的三层架构，并围绕智能入库、动态储位优化、无人化出库与能耗管控设计多源数据预测引擎、库存优化模型与异常诊断机制；陈滨与游强华[9]基于大语言模型与检索增强生成（RAG）技术构建图书馆智能问答系统，为大模型结合领域知识库提供了实现范式；刘晓强[10]研究Redis集群的在线横向扩展方法，为高并发访问下的缓存与容量扩展提供了工程方案。这些成果表明智能化与高性能是当前研究的热点方向，但大模型的应用多停留在独立问答系统，尚未与业务数据、事务操作形成闭环。',
'综合来看，国内研究呈现技术栈趋于统一、业务覆盖日趋完整、感知与智能技术不断引入的特点，但仍存在三方面不足：其一，研究对象偏向大型企业、自动化立体库与特定行业深度定制，面向中小仓储的低成本轻量化整体方案较少；其二，库存防超卖、账实一致与全程追溯等关键机制多以功能描述带过，缺少可复现的事务设计与验证数据；其三，对仓管员现场作业的移动作业支持以及面向管理者的预警看板设计仍显不足。',
'此外，中小仓储企业的作业规模有限、信息化预算普遍紧张，单据格式多样、人员流动频繁，现场作业以扫码枪与PDA为主；系统不仅要覆盖出入库、盘点与预警等完整业务流程，还须在部署方式、学习成本与运行开销上保持轻量。现有成果多针对单一环节或特定行业改进，对入库、出库、库存、盘点与预警之间的数据贯通关注不足，尚未形成可复用的轻量整体方案。因此，面向中小仓储设计一套覆盖主数据、单据流转、库存一致性与智能预警的完整系统，既有现实需求，也有明确的研究价值，并可在毕业设计周期内完成从设计到测试的完整闭环。',
'（二）国外研究现状',
'国外对仓储管理系统的研究起步较早，早期成果集中于以业务功能为中心的信息系统实现。Zhou[11]基于Java设计并实现仓库信息管理系统，覆盖入库、出库与库存查询等核心业务，代表了以数据库事务为支撑的传统实现思路，但该系统在实时性、并发控制与决策支持方面能力有限。',
'近年来，国外研究更多与自动化、可视化及智能优化技术相结合。Li等[12]基于Unity3D构建智能仓储可视化平台，并改进A*路径规划算法以优化库内作业路径，将三维可视化与路径优化引入仓储管理；Berlec等[13]探索利用大语言模型实现去中心化仓储管理，通过概念验证说明大模型在仓储任务理解与决策辅助方面的潜力；Kalafat等[14]采用近似动态规划构建内部补货流程的集成框架，从算法层面优化补货与库存决策；Kronova等[15]运用聚类分析支持仓储物流流程的建模与数字化，为流程标准化提供了数据分析方法；Privalov与Stupina[16]研究Redis缓存机制对Web信息系统效率的提升作用，为高并发场景下的性能优化提供参考。',
'总体而言，国外研究在算法优化与智能决策方面优势明显，但研究对象多为投入充足的大型仓库，单据体系与作业习惯同国内中小仓储差异较大，成果多为局部模块或概念验证，难以直接复用。',
'（三）存在问题与发展趋势',
'结合上述研究可以看出，当前仓储管理系统的研究与应用仍存在四方面问题：一是中小仓储的低成本方案供给不足，商业软件价格高、开源方案功能残缺；二是库存一致性控制机制不健全，并发扣减、超卖防护与对账校验缺少系统化设计；三是单据与库存变动之间缺乏强关联，流程追溯与盘点闭环不完整，差异难以定位；四是智能能力与业务系统割裂，大模型应用多停留在独立问答。',
'未来该领域的发展趋势主要体现在四个方面：一是前后端分离与轻量化部署仍将是中小型系统的主流架构，微服务按业务规模渐进引入；二是库存一致性由单点校验转向“事务控制＋并发控制＋流水审计”的组合机制，账实一致成为核心指标；三是条码化与移动作业成为现场标配，PDA扫码逐步替代纸质单据；四是大模型通过RAG与工具调用嵌入业务系统，在库存查询、异常诊断与补货建议中发挥辅助作用。本课题即聚焦中小仓储场景下的架构轻量化、库存一致性与智能辅助三个关键点展开研究。',
]
for i, s in enumerate(P):
    add_para(c, s, bold=(i == 0 or s == '（二）国外研究现状' or s == '（三）存在问题与发展趋势'))

# ---------- 7. 三、研究内容和方法 ----------
c = t2.rows[0].cells[0]
clear_after(c, 0)

P = [
'（一）研究内容（设计内容）',
'本课题以智能仓储管理系统的完整开发流程为研究内容，面向中小型仓储应用场景，基于Spring Boot与Vue的前后端分离架构，依次开展需求分析、系统设计、系统实现与系统测试四个阶段的工作，具体内容如下。',
'1.需求分析：通过业务调研梳理中小仓储的核心作业流程，包括收货、验收、上架、存储、拣货、复核、发货与盘点等环节；明确仓管员与管理员两类角色的职责边界，绘制功能用例图；从经济、技术、操作三个方面开展可行性分析；并从响应时间、并发能力、数据安全、可用性与可维护性等角度提出非功能需求指标，形成需求规格说明。',
'2.系统设计：完成系统总体架构设计，明确前端、后端与数据库的分层结构与交互方式；设计系统功能结构，划分登录鉴权、商品与库位主档、入库管理、出库管理、库存管理、盘点管理、安全库存预警、工作台看板、移动作业与AI助手等功能模块；设计登录、入库、出库、盘点等核心业务流程；围绕用户与角色、商品与分类、库位、入库单与明细、出库单与明细、库存与库存流水、盘点等核心实体，设计12张数据表的概念模型与逻辑结构，并通过主外键、唯一约束与审计字段保证数据完整性。',
'3.关键机制研究：研究库存一致性控制方法，采用“条件扣减＋乐观锁”在数据库层保证并发出库时库存不被扣减为负；研究以库存流水记录每一次数量变动，使单据、流水与库存三方可通过单号与时间戳对账，实现账实一致与全程可追溯；研究安全库存阈值的预警触发规则以及盘点差异的自动调整逻辑。',
'4.系统实现：后端基于Spring Boot 3构建，采用MyBatis-Plus完成数据持久化与乐观锁控制，集成Sa-Token实现登录鉴权与角色权限控制，集成Spring AI接入大模型实现AI助手；前端基于Vue 3与Ant Design Vue构建，采用组件化开发与路由权限控制；数据统一存储于MySQL 8.0。实现登录鉴权、商品与库位主档、入库管理、出库管理、库存管理、盘点管理、安全库存预警、工作台看板、PDA移动作业与AI助手等功能，并针对PDA小屏设备完成界面适配。',
'5.系统测试：设计覆盖主要业务流程的功能测试用例，采用接口脚本测试、浏览器真实操作与数据库对账相结合的方式进行验证；针对并发出库场景设计压力测试，验证防超卖机制的有效性；同时开展性能测试与权限安全测试，记录测试结果并分析缺陷成因，形成测试结论。',
'（二）研究方法（设计方法）',
'1.需求分析法：采用文献调研、业务流程观察与关键用户访谈相结合的方式收集需求，通过用例建模与需求清单对需求进行分类与优先级排序，确保需求可追踪、可验证。',
'2.文献研究法：通过中国知网、维普及IEEE Xplore、Applied Sciences等数据库检索仓储管理系统、前后端分离架构与库存一致性控制相关文献，梳理研究现状与技术路线，为方案设计提供理论与经验支撑。',
'3.技术调研与对比法：对Spring Boot、MyBatis-Plus、Sa-Token、Spring AI、Vue 3、Ant Design Vue与MySQL等候选技术进行功能、性能、生态与学习成本的对比分析，结合课题规模确定最终技术栈。',
'4.系统设计与建模法：采用结构化分析与面向对象设计相结合的方法，使用功能结构图、流程图、用例图与E-R图等工具完成系统设计与数据库建模，保证设计成果规范、可评审。',
'5.原型迭代开发法：采用迭代式原型开发模式，先完成登录、入库、出库等核心链路的可运行原型，再逐步扩展盘点、预警、看板、移动作业与AI助手等功能，通过多轮迭代修正设计缺陷。',
'6.测试验证法：采用黑盒功能测试与白盒数据核对相结合的方式，通过接口脚本、浏览器真实操作、数据库对账与并发压测验证系统的正确性、一致性与稳定性。',
'（三）论文写作大纲',
'第1章 绪论：阐述研究背景、研究目的与意义，综述国内外研究现状并指出现有问题，说明研究内容与开发工具，介绍Vue.js、Spring Boot、B/S架构与MySQL等关键技术。',
'第2章 需求分析：开展经济、技术与操作可行性分析，梳理仓管员与管理员的功能用例，明确性能、安全与可维护性等非功能需求。',
'第3章 系统设计：给出系统功能结构图与登录、入库等核心业务流程，完成数据库概念模型与逻辑结构设计。',
'第4章 系统实现：阐述用户模块与管理员模块的关键功能实现，包括登录鉴权、入库管理、库存管理与AI助手等，并说明库存防超卖与流水追溯的实现过程。',
'第5章 系统测试：说明测试目的与测试环境，设计并执行出入库等功能测试用例，给出测试结论。',
'第6章 结论与展望：总结课题完成的主要工作与成果，分析存在的不足，提出后续优化方向。',
]
for i, s in enumerate(P):
    add_para(c, s, bold=(i == 0 or s in ('（二）研究方法（设计方法）', '（三）论文写作大纲')))

# ---------- 8. 进度安排 ----------
c = t2.rows[1].cells[0]
clear_after(c, 0)

P = [
'本课题按照“资料准备—需求与设计—核心功能开发—扩展功能与调试—测试与论文撰写—查重答辩”的阶段推进，各阶段安排如下。',
'1.2026年10月12日—2026年10月18日：与指导教师商讨智能仓储管理系统的研究内容与技术路线，确定选题方向，收集并阅读相关文献，为撰写开题报告做准备。',
'2.2026年10月19日—2026年11月29日：完成需求分析与技术选型，撰写开题报告并反复修改定稿，按期提交学院审核。',
'3.2026年11月30日—2027年1月10日：完成系统总体设计、功能结构设计与数据库设计，搭建前后端开发环境，完成登录鉴权、商品与库位主档等基础模块开发。',
'4.2027年1月11日—2027年2月20日：完成入库、出库、库存与盘点等核心业务模块开发，实现库存防超卖与流水追溯机制，撰写论文前三章。',
'5.2027年2月21日—2027年3月7日：完成安全库存预警、工作台看板、移动作业与AI助手模块，开展系统整体调试与漏洞检查，整理资料并提交论文初稿。',
'6.2027年3月8日—2027年3月14日：参加毕业（设计）论文中期检查，根据检查意见完善系统功能与论文内容。',
'7.2027年3月15日—2027年3月28日：完成系统功能测试与性能测试，整理测试数据与图表，修改论文初稿至基本定稿。',
'8.2027年3月29日—2027年4月25日：进行论文查重与修改完善，统一格式与参考文献著录，直至论文定稿。',
'9.2027年4月26日—2027年5月18日：提交答辩申请，准备答辩材料与系统演示，参加论文答辩并完成最终定稿。',
]
for i, s in enumerate(P):
    add_para(c, s, indent=(i > 0))

# ---------- 9. 参考文献 ----------
c = t2.rows[2].cells[0]
idx = None
for i, p in enumerate(c.paragraphs):
    if '参考文献' in p.text:
        idx = i
        break
if idx is None:
    for p in list(c.paragraphs):
        p._element.getparent().remove(p._element)
    p = c.add_paragraph()
    style_para(p, indent=False)
    style_run(p.add_run('参考文献'), bold=True)
else:
    clear_after(c, idx)

REFS = [
'[1] 王玉魁, 李峰, 乔彦超, 等. 基于Springboot与Vue框架的仓储管理系统设计与实现[J]. 河南科技, 2024, 51(18): 29-33.',
'[2] 王魁生, 杨柳. 基于微服务的智能制造仓储系统研究与应用[J]. 电脑知识与技术, 2024, 20(6): 68-70.',
'[3] 吕志强. 基于Vue前端开发框架的管理系统设计[J]. 电脑知识与技术, 2024, 20(36): 56-59.',
'[4] 朱嘉涵, 何治斌, 陆昊, 等. 基于NodeJS+VueJS的船舶机务管理系统的设计与实现[J]. 计算机应用与软件, 2024, 41(11): 39-45+77.',
'[5] 李川, 刘洲洲. 基于物联网的智能仓储系统设计与研究[J]. 信息技术, 2025(2): 34-39+45.',
'[6] 陶奉春. 基于无线传感器网络的工厂仓库管理系统设计[J]. 电脑知识与技术, 2024, 20(31): 102-104.',
'[7] 邓庆野, 王鑫, 龙鹏, 等. 面向机床行业的智能仓储管理系统设计[J]. 制造技术与机床, 2025(11): 224-231.',
'[8] 朱永琴, 马民生. 智能仓储管理: 应用物联网与人工智能[J]. 物流科技, 2025, 48(18): 158-161+165.',
'[9] 陈滨, 游强华. 基于LLM与RAG的图书馆智能问答系统设计[J]. 计算机应用文摘, 2025(6): 164-166.',
'[10] 刘晓强. 基于纳管的Redis集群在线横向扩展的设计与实现[J]. 电脑与电信, 2024(4): 102-105.',
'[11] Zhou Y. Design and Implementation of Warehouse Information Management System Based on Java[J]. Journal of Electronics and Information Science, 2025, 10(2): 56-63.',
'[12] Li Y, Xie T, Zhou J, et al. Development of Unity3D-Based Intelligent Warehouse Visualization Platform with Enhanced A-Star Path Planning Algorithm[J]. Applied Sciences, 2025, 15(22): 12202.',
'[13] Berlec T, Corn M, Varljen S, et al. Exploring Decentralized Warehouse Management Using Large Language Models: A Proof of Concept[J]. Applied Sciences, 2025, 15(10): 5734.',
'[14] Kalafat I, Hekimoglu M, Yuekaya A D, et al. An Integrated Framework for Internal Replenishment Processes of Warehouses Using Approximate Dynamic Programming[J]. Applied Sciences, 2025, 15(14): 7767.',
'[15] Kronova J, Izarikova G, Trebuna P, et al. Application Cluster Analysis as a Support form Modelling and Digitalizing the Logistics Processes in Warehousing[J]. Applied Sciences, 2024, 14(11): 4343.',
'[16] Privalov M V, Stupina M V. Improving web-oriented information systems efficiency using Redis caching mechanisms[J]. Indonesian Journal of Electrical Engineering and Computer Science, 2025, 33(3): 1667-1675.',
]
for s in REFS:
    add_para(c, s, indent=False, hang=True)

# ---------- 9.5 微调表头列宽：让“计算机科学与技术学院”与学号单行显示 ----------
t1 = doc.tables[0]
W = [1191, 2789, 1191, 992, 992, 1962]
for g, w in zip(t1._tbl.tblGrid.findall(qn('w:gridCol')), W):
    g.set(qn('w:w'), str(w))
for row in t1.rows:
    ci = 0
    for tc in row._tr.findall(qn('w:tc')):
        gs = 1
        tcPr = tc.find(qn('w:tcPr'))
        if tcPr is not None and tcPr.find(qn('w:gridSpan')) is not None:
            gs = int(tcPr.find(qn('w:gridSpan')).get(qn('w:val')))
        w = sum(W[ci:ci + gs])
        ci += gs
        tcW = tcPr.find(qn('w:tcW')) if tcPr is not None else None
        if tcW is None:
            tcW = OxmlElement('w:tcW')
            tcPr.insert(0, tcW)
        tcW.set(qn('w:w'), str(w))
        tcW.set(qn('w:type'), 'dxa')

# 表头单元格左右边距收窄，保证长文本单行显示
cellMar = t1._tbl.tblPr.find(qn('w:tblCellMar'))
if cellMar is None:
    cellMar = OxmlElement('w:tblCellMar')
    t1._tbl.tblPr.append(cellMar)
for side in ('w:left', 'w:right'):
    node = cellMar.find(qn(side))
    if node is None:
        node = OxmlElement(side)
        cellMar.append(node)
    node.set(qn('w:w'), '40')
    node.set(qn('w:type'), 'dxa')

# 清掉表1单元格内的多余空段落
for row in t1.rows:
    for c in row.cells:
        for para in list(c.paragraphs):
            if not para.text.strip() and len(c.paragraphs) > 1:
                para._p.getparent().remove(para._p)

# ---------- 10. 保留模板分节（页码、表格宽度与意见栏高度均依赖分节） ----------
for p in doc.paragraphs:
    if not p.text.strip() and p._p.pPr is not None:
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = Pt(1)

doc.save(OUT)
print('saved:', OUT, os.path.getsize(OUT))